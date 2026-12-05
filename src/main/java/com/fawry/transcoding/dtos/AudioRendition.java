package com.fawry.transcoding.dtos;

/**
 * AudioRedintion
 */
public class AudioRendition {
    public RedintionMode mode;
    public String codec;
    public int channels;
    public int sampleRate;
    public int bitRate;

    public AudioRendition() {
        this.mode = RedintionMode.COPY;
    }

    public AudioRendition(RedintionMode mode, String codec, int channels, int sampleRate, int bitRate) {
        this.mode = mode;
    }
}
