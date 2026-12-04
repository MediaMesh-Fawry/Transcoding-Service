package com.fawry.transcoding.dtos;

public class RenditionPlan {
    public String inputFile, outputFile;
    public VideoRendition videoRedintion;
    public AudioRendition audioStream;

    public RenditionPlan(String inputFile, String outputFile, VideoRendition videoRedintion, AudioRendition audioStream) {
        this.inputFile = inputFile;
        this.outputFile = outputFile;
        this.videoRedintion = videoRedintion;
        this.audioStream = audioStream;
    }
}
