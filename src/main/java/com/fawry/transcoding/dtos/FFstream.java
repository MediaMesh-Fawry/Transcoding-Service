package com.fawry.transcoding.dtos;

/**
 * FFstream
 */
public abstract class FFstream {
    public int index;
    public String codec;

    public FFstream(int index, String codec) {
        this.index = index;
        this.codec = codec;
    }
}
