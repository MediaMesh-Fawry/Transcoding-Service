package com.fawry.transcoding.shared;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fawry.transcoding.dtos.FFVideoStream;
import com.fawry.transcoding.shared.clients.FFmpegClient;

import tools.jackson.databind.ObjectMapper;

public class FFmpegClientTests {
    private static final String TEST_VIDEO_URL =
        "https://avtshare01.rz.tu-ilmenau.de/avt-vqdb-uhd-1/test_1/segments/bigbuck_bunny_8bit_15000kbps_1080p_60.0fps_h264.mp4";

    private Path testDirectory;
    private ServerSocket timeoutServer;
    private ExecutorService timeoutServerExecutor;
    private CountDownLatch releaseTimeoutServer;
    private CountDownLatch timeoutServerAcceptedConnection;
    private Future<?> timeoutServerTask;

    @BeforeEach
    void createTestDirectory() throws IOException {
        testDirectory = Files.createTempDirectory("ffmpeg-client-tests-");
    }

    @AfterEach
    void cleanUpTestResources() throws Exception {
        if (releaseTimeoutServer != null) {
            releaseTimeoutServer.countDown();
        }
        if (timeoutServer != null) {
            timeoutServer.close();
        }
        if (timeoutServerExecutor != null) {
            timeoutServerExecutor.shutdownNow();
        }
        if (timeoutServerTask != null) {
            timeoutServerTask.get(1, TimeUnit.SECONDS);
        }
        if (testDirectory != null) {
            try (var paths = Files.walk(testDirectory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    @Test
    void ffprobeWhenGivenTestVideoThenReturnsMediaMetadata() {
        var client = new FFmpegClient(new ObjectMapper(), Duration.ofSeconds(15));
        var result = client.ffprobe(TEST_VIDEO_URL);

        assertNotNull(result.format);
        assertNotNull(result.streams);
        assertTrue(result.streams.length > 0);
        assertTrue(
            java.util.Arrays.stream(result.streams)
                .filter(FFVideoStream.class::isInstance)
                .map(FFVideoStream.class::cast)
                .anyMatch(stream -> stream.resolution.width == 1920 && stream.resolution.height == 1080)
        );
    }

    @Test
    void ffprobeWhenGivenInvalidUrlThenThrowsRuntimeException() {
        assertThrows(
            RuntimeException.class,
            () -> new FFmpegClient(new ObjectMapper()).ffprobe("http://127.0.0.1:1/not-a-video.mp4")
        );
    }

    @Test
    void ffprobeWhenProcessFailsThenThrowsRuntimeException() throws IOException {
        Path invalidVideo = testDirectory.resolve("not-a-video.mp4");
        Files.writeString(invalidVideo, "not a media file");

        assertThrows(
            RuntimeException.class,
            () -> new FFmpegClient(new ObjectMapper()).ffprobe(invalidVideo.toString())
        );
    }

    @Test
    void ffprobeWhenProcessTimesOutThenThrowsRuntimeException() throws Exception {
        String delayedUrl = startStalledHttpServer();
        FFmpegClient client = new FFmpegClient(new ObjectMapper(), Duration.ofMillis(500));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> client.ffprobe(delayedUrl));

        assertTrue(exception.getMessage().contains("FFprobe timed out"));
        assertTrue(timeoutServerAcceptedConnection.await(1, TimeUnit.SECONDS));
    }

    @Test
    void ffmpegWhenGivenValidTranscodingCommandThenReturnsOutput() throws IOException {
        Path output = testDirectory.resolve("encoded.mp4");
        String command = "ffmpeg -hide_banner -loglevel error -nostdin -y -i \"" + TEST_VIDEO_URL
            + "\" -t 0.1 -vf scale=160:-2 -an -c:v libx264 -preset ultrafast -threads 1 \""
            + output + "\"";

        String result = new FFmpegClient(new ObjectMapper(), Duration.ofSeconds(15)).ffmpeg(command);

        assertNotNull(result);
        assertTrue(Files.size(output) > 0);
    }

    @Test
    void ffmpegWhenGivenInvalidCommandThenThrowsRuntimeException() {
        assertThrows(
            RuntimeException.class,
            () -> new FFmpegClient(new ObjectMapper()).ffmpeg("ffmpeg -this-option-does-not-exist")
        );
    }

    @Test
    void ffmpegWhenProcessFailsThenThrowsRuntimeException() throws IOException {
        Path invalidVideo = testDirectory.resolve("not-a-video.mp4");
        Path output = testDirectory.resolve("failed-output.mp4");
        Files.writeString(invalidVideo, "not a media file");
        String command = "ffmpeg -hide_banner -loglevel error -nostdin -y -i \"" + invalidVideo
            + "\" -t 0.1 -an \"" + output + "\"";

        assertThrows(RuntimeException.class, () -> new FFmpegClient(new ObjectMapper()).ffmpeg(command));
    }

    @Test
    void ffmpegWhenProcessTimesOutThenThrowsRuntimeException() {
        Path output = testDirectory.resolve("timed-out.mp4");
        String command = "ffmpeg -hide_banner -loglevel error -nostdin -y -re -f lavfi "
            + "-i testsrc2=size=128x72:rate=1 -t 5 -an -c:v libx264 -preset ultrafast -threads 1 \""
            + output + "\"";
        FFmpegClient client = new FFmpegClient(new ObjectMapper(), Duration.ofMillis(500));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> client.ffmpeg(command));

        assertTrue(exception.getMessage().contains("FFmpeg timed out"));
    }

    private String startStalledHttpServer() throws IOException {
        timeoutServer = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
        releaseTimeoutServer = new CountDownLatch(1);
        timeoutServerAcceptedConnection = new CountDownLatch(1);
        timeoutServerExecutor = Executors.newSingleThreadExecutor();
        timeoutServerTask = timeoutServerExecutor.submit(() -> {
            try (Socket ignored = timeoutServer.accept()) {
                timeoutServerAcceptedConnection.countDown();
                releaseTimeoutServer.await();
            } catch (IOException e) {
                if (!timeoutServer.isClosed()) {
                    throw new UncheckedIOException(e);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        return "http://127.0.0.1:" + timeoutServer.getLocalPort() + "/delayed.mp4";
    }
}
