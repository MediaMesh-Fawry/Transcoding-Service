package com.fawry.transcoding.models;

import com.fawry.transcoding.dtos.AudioRendition;
import com.fawry.transcoding.dtos.VideoRendition;

public class RenditionPlan {
    public String inputFile;
    public VideoRendition videoRedintion;
    public AudioRendition audioStream;
    public String playlistPath;

    public RenditionPlan(String inputFile, VideoRendition videoRedintion, AudioRendition audioStream, String playlistPath) {
        this.inputFile = inputFile;
        this.videoRedintion = videoRedintion;
        this.audioStream = audioStream;
        this.playlistPath = playlistPath;
    }
}
