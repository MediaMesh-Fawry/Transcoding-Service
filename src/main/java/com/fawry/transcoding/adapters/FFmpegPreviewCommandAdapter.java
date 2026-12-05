package com.fawry.transcoding.adapters;

public class FFmpegPreviewCommandAdapter {
    public static String toCommand(String inputFile, String outputFile, int width) {
        return String.format("ffmpeg -y -i %s -t 30 -vf \"scale=%d:-2\" -c:v libx264 -preset veryfast -crf 28 -c:a aac -b:a 96k -movflags +faststart %s",
                inputFile, width, outputFile
        );
    }
}
