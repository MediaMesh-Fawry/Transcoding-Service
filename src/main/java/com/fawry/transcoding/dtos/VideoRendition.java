package com.fawry.transcoding.dtos;

import com.fawry.transcoding.shared.data.Resolution;

/**
 * VideoRedintion
 */
public class VideoRendition {
    RedintionMode mode;
    String codec;
    Resolution resolution;
    double frameRate;
    int bitRate;

    public VideoRendition(RedintionMode mode, String codec, Resolution resolution, double frameRate, int bitRate) {
        this.mode = mode;
        this.codec = codec;
        this.resolution = resolution;
        this.frameRate = frameRate;
        this.bitRate = bitRate;
    }
}
