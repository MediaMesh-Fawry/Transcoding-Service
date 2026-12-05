package com.fawry.transcoding.shared.data;

/**
 * Resolution
 */
public class Resolution {
    public int width, height, bestBitrate;

    public Resolution(int width, int height, int bestBitrate) {
        this.width = width;
        this.height = height;
        this.bestBitrate = bestBitrate;
    }
}
