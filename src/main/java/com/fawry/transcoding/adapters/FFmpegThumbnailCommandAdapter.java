package com.fawry.transcoding.adapters;

public class FFmpegThumbnailCommandAdapter {
    public static String toCommand(String inputFile, String outputFile, int width) {
        return String.format("ffmpeg -y --s 2 -i %s -vf \"scale=%d:-2\" -frames:v -q:v 3 %s", inputFile, width, outputFile);
    }
}
