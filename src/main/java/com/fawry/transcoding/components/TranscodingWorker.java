package com.fawry.transcoding.components;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fawry.transcoding.adapters.FFmpegPreviewCommandAdapter;
import com.fawry.transcoding.adapters.FFmpegRenditionCommandAdapter;
import com.fawry.transcoding.adapters.FFmpegThumbnailCommandAdapter;
import com.fawry.transcoding.dtos.FFprobeResponse;
import com.fawry.transcoding.dtos.ObjectAccessResponse;
import com.fawry.transcoding.dtos.UploadFileRequest;
import com.fawry.transcoding.managers.ProcessingPlanner;
import com.fawry.transcoding.models.RenditionPlan;
import com.fawry.transcoding.models.TranscodingJob;
import com.fawry.transcoding.services.FileStorageService;
import com.fawry.transcoding.services.JobExecutionService;
import com.fawry.transcoding.shared.clients.FFmpegClient;
import com.fawry.transcoding.shared.exceptions.LeaseLostException;
import com.fawry.transcoding.shared.generators.MasterPlaylistGenerator;

@Component 
public class TranscodingWorker {

    private final JobExecutionService jobExecutionService;
    private final ScheduledExecutorService heartbeatExecutor;

    @Value ("${transcoding.worker.poll-interval-ms:500}")
    private long pollInterval;

    @Value ("${transcoding.worker.lease-duration-seconds:30}")
    private int leaseDuration;

    @Value ("${transcoding.worker.heartbeat-interval-seconds:10}")
    private int heartbeatInterval;

    private final RestClient ingestionClient;
    private final FileStorageService fileStorageService;
    private final FFmpegClient ffmpegClient;

    public TranscodingWorker(
        JobExecutionService jobExecutionService,
        ScheduledExecutorService heartbeatExecutor,
        RestClient restClient,
        FileStorageService fileStorageService,
        FFmpegClient ffmpegClient
    ) {
        this.jobExecutionService = jobExecutionService;
        this.heartbeatExecutor = heartbeatExecutor;
        this.ingestionClient = restClient;
        this.fileStorageService = fileStorageService;
        this.ffmpegClient = ffmpegClient;
    }

    public void run(String workerId, AtomicBoolean running) {
        while (running.get() && !Thread.currentThread().isInterrupted()) {
            try {
                Optional<TranscodingJob> result = jobExecutionService.claim(workerId, leaseDuration);
                if (result.isEmpty()) {
                    Thread.sleep(pollInterval);
                    continue;
                }

                process(workerId, result.get());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {

            }
        }
    }

    private void process(
        String workerId,
        TranscodingJob job
    ) {
        UUID jobId = job.getId();
        UUID leaseToken = job.getLeaseToken();

        AtomicBoolean leaseLost = new AtomicBoolean(false);

        ScheduledFuture<?> heartbeat = heartbeatExecutor.scheduleAtFixedRate(() -> {
            try {
                boolean renewed = jobExecutionService.heartbeat(jobId, workerId, leaseToken, leaseDuration);
                if (!renewed) {
                    leaseLost.set(true);
                }
            } catch (Exception e) {
                leaseLost.set(true);
            }
        }, heartbeatInterval, heartbeatInterval, TimeUnit.SECONDS);

        try {
            Path parentDir = Path.of("transcoding/" + jobId.toString() + "/attempt-" + job.getAttempts());
            
            // Download the media file
            ObjectAccessResponse objectAccess = ingestionClient.post().uri("/storage/{id}", job.getMediaId()).retrieve().body(ObjectAccessResponse.class);
            fileStorageService.downloadToServerStorage(objectAccess.presignedUrl, parentDir, "source.mp4");
            ensureLeaseValid(leaseLost);
            
            String sourceFile = parentDir + "/source.mp4";

            // Probe the media file
            FFprobeResponse probeResponse = ffmpegClient.ffprobe(sourceFile);
            ensureLeaseValid(leaseLost);

            // Build a processing plan
            List<RenditionPlan> processingPlan = ProcessingPlanner.makeProcessingPlan(probeResponse, parentDir.toString());

            // Execute the processing plan using FFmpeg
            String thumbnailCommand = FFmpegThumbnailCommandAdapter.toCommand(sourceFile, parentDir + "/thumbnail.jpg", 200);
            ffmpegClient.ffmpeg(thumbnailCommand);
            ensureLeaseValid(leaseLost);

            String previewCommand = FFmpegPreviewCommandAdapter.toCommand(sourceFile, parentDir + "/preview.mp4", 400);
            ffmpegClient.ffmpeg(previewCommand);
            ensureLeaseValid(leaseLost);

            for (RenditionPlan plan : processingPlan) {
                String command = FFmpegRenditionCommandAdapter.toCommand(plan);
                ensureLeaseValid(leaseLost);
                ffmpegClient.ffmpeg(command);
            }

            // Generate master playlist
            MasterPlaylistGenerator.generate(processingPlan, parentDir + "/master.m3u8");

            // Upload the generated files to storage
            List<Path> files;
            try (Stream<Path> walk = Files.walk(parentDir)) {
                files = walk.filter(Files::isRegularFile).toList();
            }

            ensureLeaseValid(leaseLost);
            for (Path file : files) {
                UploadFileRequest payload = new UploadFileRequest(parentDir.relativize(file).toString().replace('\\', '/'), Files.size(file));

                ObjectAccessResponse uploadAccess = ingestionClient
                .post().uri("/storage/upload")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(ObjectAccessResponse.class);
                
                fileStorageService.uploadToServerStorage(uploadAccess.presignedUrl, file);
            }

            if (leaseLost.get()) return;
            boolean completed = jobExecutionService.complete(jobId, workerId, leaseToken);
            if (!completed) {
                // TODO: Handle error
            }
        } catch (Exception e) {
            // TODO: Handle error
        } finally {
            heartbeat.cancel(false);
        }
    }

    private void ensureLeaseValid(AtomicBoolean leaseLost) {
        if (leaseLost.get()) {
            throw new LeaseLostException("Job lease lost");
        }
    }
}
