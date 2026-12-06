package com.fawry.transcoding.shared.clients;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fawry.transcoding.dtos.FFAudioStream;
import com.fawry.transcoding.dtos.FFformat;
import com.fawry.transcoding.dtos.FFprobeResponse;
import com.fawry.transcoding.dtos.FFstream;
import com.fawry.transcoding.dtos.FFVideoStream;
import com.fawry.transcoding.shared.data.Resolution;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service 
public class FFmpegClient {
    private final ObjectMapper objectMapper;
    private final Duration timeout;

    @Autowired
    public FFmpegClient(ObjectMapper objectMapper) {
        this(objectMapper, Duration.ofSeconds(30));
    }

    public FFmpegClient(ObjectMapper objectMapper, Duration timeout) {
        this.objectMapper = objectMapper;
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        if (timeout.isZero() || timeout.isNegative()) {
            throw new IllegalArgumentException("timeout must be positive");
        }
    }

    public FFprobeResponse ffprobe(String filepath) {

        ProcessBuilder builder = new ProcessBuilder("ffprobe", "-v", "quiet", "-print_format", "json", "-show_format", "-show_streams", filepath);
        try {
            String output = execute(builder);
            return parseProbeResponse(output);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public String ffmpeg(String args) {
        try {
            List<String> command = splitArguments(args);
            if (!command.isEmpty() && (command.get(0).equalsIgnoreCase("ffmpeg")
                || command.get(0).equalsIgnoreCase("ffmpeg.exe"))) {
                command.remove(0);
            }
            if (command.isEmpty()) {
                throw new IllegalArgumentException("FFmpeg command arguments must not be empty");
            }
            command.add(0, "ffmpeg");
            return execute(new ProcessBuilder(command));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String execute(ProcessBuilder builder) throws IOException, InterruptedException, ExecutionException {
        Process process = builder.redirectErrorStream(true).start();
        CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> {
            try (ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
                process.getInputStream().transferTo(buffer);
                return buffer.toString(StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
            process.destroyForcibly();
            process.waitFor();
            throw new RuntimeException(toolName(builder) + " timed out");
        }

        if (process.exitValue() != 0) {
            throw new RuntimeException(toolName(builder) + " failed with exit code " + process.exitValue());
        }
        return output.get();
    }

    private static String toolName(ProcessBuilder builder) {
        return "ffprobe".equalsIgnoreCase(builder.command().get(0)) ? "FFprobe" : "FFmpeg";
    }

    private FFprobeResponse parseProbeResponse(String output) throws Exception {
        JsonNode root = objectMapper.readTree(output);
        FFprobeResponse response = new FFprobeResponse();

        JsonNode format = root.get("format");
        response.format = new FFformat();
        response.format.filename = format.get("filename").asString();
        response.format.nbStreams = format.get("nb_streams").asString();
        response.format.startTime = format.get("start_time").asDouble();
        response.format.duration = format.get("duration").asDouble();
        response.format.size = format.get("size").asString();

        JsonNode streams = root.get("streams");
        response.streams = new FFstream[streams.size()];
        for (int i = 0; i < streams.size(); i++) {
            JsonNode stream = streams.get(i);
            int index = stream.get("index").asInt();
            String codec = stream.get("codec_name").asString();
            int bitRate = integerValue(stream.get("bit_rate"));

            if ("video".equals(stream.get("codec_type").asString())) {
                int width = stream.get("width").asInt();
                int height = stream.get("height").asInt();
                String frameRate = stream.get("avg_frame_rate").asString();
                response.streams[i] = new FFVideoStream(
                    index,
                    codec,
                    new Resolution(width, height, bitRate),
                    parseFrameRate(frameRate),
                    bitRate
                );
            } else if ("audio".equals(stream.get("codec_type").asString())) {
                response.streams[i] = new FFAudioStream(
                    index,
                    codec,
                    integerValue(stream.get("channels")),
                    integerValue(stream.get("sample_rate")),
                    bitRate
                );
            } else {
                response.streams[i] = new FFstream(index, codec);
            }
        }
        return response;
    }

    private static int integerValue(JsonNode value) {
        if (value == null || value.isNull()) {
            return 0;
        }
        return value.asInt();
    }

    private static double parseFrameRate(String value) {
        String[] parts = value.split("/", 2);
        if (parts.length == 2) {
            double numerator = Double.parseDouble(parts[0]);
            double denominator = Double.parseDouble(parts[1]);
            return denominator == 0 ? 0 : numerator / denominator;
        }
        return Double.parseDouble(value);
    }

    private static List<String> splitArguments(String args) {
        Objects.requireNonNull(args, "args");
        List<String> arguments = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;

        for (int i = 0; i < args.length(); i++) {
            char character = args.charAt(i);
            if (character == '"') {
                quoted = !quoted;
            } else if (Character.isWhitespace(character) && !quoted) {
                if (current.length() > 0) {
                    arguments.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(character);
            }
        }
        if (quoted) {
            throw new IllegalArgumentException("Unterminated quoted FFmpeg argument");
        }
        if (current.length() > 0) {
            arguments.add(current.toString());
        }
        return arguments;
    }
}
