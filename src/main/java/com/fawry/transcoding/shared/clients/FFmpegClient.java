package com.fawry.transcoding.shared.clients;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.fawry.transcoding.dtos.FFprobeResponse;

import tools.jackson.databind.ObjectMapper;

@Service 
public class FFmpegClient {
    private final ObjectMapper objectMapper;

    public FFmpegClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public FFprobeResponse ffprobe(String filepath) {
        String command = String.format("ffprobe -v quiet -print_format json -show_format -show_streams %s", filepath);

        ProcessBuilder builder = new ProcessBuilder(command.split(" "));
        try {
            Process process = builder.start();
            String output;
            
            try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8)
            )) {
                output = reader.lines().collect(Collectors.joining(System.lineSeparator()));
            }

            boolean finished = process.waitFor(30, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new RuntimeException("FFprobe timed out");
            }

            int exitCode = process.exitValue();
            if (exitCode != 0) {
                throw new RuntimeException("FFprobe failed with exit code " + exitCode);
            }
            return objectMapper.readValue(output, FFprobeResponse.class);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
