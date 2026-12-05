package com.fawry.transcoding.services;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Duration;

@Service
public class FileStorageService {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public Path downloadToServerStorage(String presignedUrl, String targetDir, String filename) 
            throws IOException, InterruptedException {
        
        Path directory = Paths.get(targetDir);
        Files.createDirectories(directory);

        String safeFilename = Paths.get(filename).getFileName().toString();
        Path finalPath = directory.resolve(safeFilename);
        
        Path tempPath = Files.createTempFile(directory, "download-", ".tmp");

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(presignedUrl))
                .timeout(Duration.ofMinutes(30))
                .GET()
                .build();

        try {
            HttpResponse<Path> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofFile(
                            tempPath,
                            StandardOpenOption.CREATE,
                            StandardOpenOption.WRITE,
                            StandardOpenOption.TRUNCATE_EXISTING
                    )
            );

            if (response.statusCode() != 200) {
                throw new IOException("Failed to download file. HTTP status: " + response.statusCode());
            }

            return Files.move(tempPath, finalPath, StandardCopyOption.REPLACE_EXISTING);

        } catch (Exception e) {
            Files.deleteIfExists(tempPath);
            throw e;
        }
    }

    public void uploadToServerStorage(String presignedUrl, Path filePath) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(presignedUrl))
                .timeout(Duration.ofMinutes(30))
                .PUT(HttpRequest.BodyPublishers.ofFile(filePath))
                .build();

        try {
            httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            throw e;
        }
    }

    public void uploadDirectory(String presignedUrl, String directory) throws IOException, InterruptedException {
        try {
        } catch (Exception e) {
            throw e;
        }
    }
}
