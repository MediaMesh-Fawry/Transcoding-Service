package com.fawry.transcoding.dtos;

import com.fawry.transcoding.shared.data.Resolution;

public class FFVideoStream extends FFstream {
    public Resolution resolution;
    public double frameRate;
    public int bitRate;

    public FFVideoStream(int index, String codec, Resolution resolution, double frameRate, int bitRate) {
        super(index, codec);
        this.resolution = resolution;
        this.frameRate = frameRate;
        this.bitRate = bitRate;
    }
}
