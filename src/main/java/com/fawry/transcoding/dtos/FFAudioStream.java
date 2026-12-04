package com.fawry.transcoding.dtos;

public class FFAudioStream extends FFstream {
    public int channels;
    public int sampleRate;
    public int bitRate;

    public FFAudioStream(int index, String codec, int channels, int sampleRate, int bitRate) {
        super(index, codec);
        this.channels = channels;
        this.sampleRate = sampleRate;
        this.bitRate = bitRate;
    }
}
