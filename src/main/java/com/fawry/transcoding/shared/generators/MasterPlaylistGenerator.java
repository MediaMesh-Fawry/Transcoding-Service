package com.fawry.transcoding.shared.generators;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.fawry.transcoding.models.RenditionPlan;

public class MasterPlaylistGenerator {
    public static void generate(List<RenditionPlan> renditions, String masterPlaylistPath) throws IOException {
        StringBuilder content = new StringBuilder();
        
        content.append("#EXTM3U\n");
        content.append("#EXT-X-VERSION:3\n\n");

        for (RenditionPlan rendition : renditions) {
            int height = rendition.videoRedintion.resolution.height;
            int width = rendition.videoRedintion.resolution.width;

            width = width - (width % 2);
            int bandwidth = rendition.videoRedintion.bitRate + 128_000;

            content.append("#EXT-X-STREAM-INF:")
                   .append("BANDWIDTH=")
                   .append(bandwidth)
                   .append(",")
                   .append("RESOLUTION=")
                   .append(width)
                   .append("x")
                   .append(height)
                   .append("\n");

            content.append(height).append("p/playlist.m3u8\n\n");

            Files.writeString(Path.of(masterPlaylistPath), content.toString(), StandardCharsets.UTF_8);
        }
    }
}
