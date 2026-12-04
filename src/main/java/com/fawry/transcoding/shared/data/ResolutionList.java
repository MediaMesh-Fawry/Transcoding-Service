package com.fawry.transcoding.shared.data;

import java.util.List;

public class ResolutionList {
    private static List<Resolution> resolutions = List.of(
        new Resolution(320, 180),
        new Resolution(640, 360),
        new Resolution(960, 540),
        new Resolution(1280, 720),
        new Resolution(1920, 1080),
        new Resolution(2560, 1440),
        new Resolution(3840, 2160)
    );

    public static List<Resolution> getResolutions() {
        return resolutions;
    }

    public static List<Resolution> getResolutions(int min, int max) {
        return resolutions.stream().filter(res -> res.height >= min && res.height <= max).toList();
    }
}
