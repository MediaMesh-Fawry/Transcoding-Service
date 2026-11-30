package com.fawry.transcoding.components;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fawry.transcoding.models.TranscodingJob;
import com.fawry.transcoding.services.JobExecutionService;

@Component 
public class TranscodingWorker {

    private final JobExecutionService jobExecutionService;
    private final ScheduledExecutorService heartbeatExecutor;

    @Value ("${transcoding.worker.poll-interval-ms:500")
    private long pollInterval;

    @Value ("${transcoding.worker.lease-duration-seconds:30}")
    private int leaseDuration;

    @Value ("${transcoding.worker.heartbeat-interval-seconds:10}")
    private int heartbeatInterval;

    public TranscodingWorker(JobExecutionService jobExecutionService, ScheduledExecutorService heartbeatExecutor) {
        this.jobExecutionService = jobExecutionService;
        this.heartbeatExecutor = heartbeatExecutor;
    }

    public void run(String workerId, AtomicBoolean running) {
        while (!running.get() && !Thread.currentThread().isInterrupted()) {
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
            // TODO: Execute FFmpeg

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
}
