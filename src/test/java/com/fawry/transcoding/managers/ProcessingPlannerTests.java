package com.fawry.transcoding.managers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fawry.transcoding.dtos.FFformat;
import com.fawry.transcoding.dtos.FFprobeResponse;
import com.fawry.transcoding.dtos.FFstream;
import com.fawry.transcoding.dtos.FFVideoStream;
import com.fawry.transcoding.dtos.RedintionMode;
import com.fawry.transcoding.models.RenditionPlan;
import com.fawry.transcoding.shared.data.Resolution;

public class ProcessingPlannerTests {
    @Test
    void makeProcessingPlanWhenVideoIs1080pThenCreatesAllMatchingRenditions() {
        FFprobeResponse probe = probeWithVideo("h264", 1920, 1080, 60.0);

        List<RenditionPlan> plan = ProcessingPlanner.makeProcessingPlan(probe, "/tmp/output");

        assertEquals(4, plan.size());
        assertRendition(plan.get(0), "/tmp/output/source.mp4", "360p", 640, 360, 700, 60.0, RedintionMode.ENCODE);
        assertRendition(plan.get(1), "/tmp/output/source.mp4", "480p", 960, 480, 1000, 60.0, RedintionMode.ENCODE);
        assertRendition(plan.get(2), "/tmp/output/source.mp4", "720p", 1280, 720, 2500, 60.0, RedintionMode.ENCODE);
        assertRendition(plan.get(3), "/tmp/output/source.mp4", "1080p", 1920, 1080, 5000, 60.0, RedintionMode.COPY);
        assertTrue(plan.stream().allMatch(item -> item.audioStream.mode == RedintionMode.COPY));
        assertTrue(plan.stream().allMatch(item -> "h264".equals(item.videoRedintion.codec)));
    }

    @Test
    void makeProcessingPlanWhenCodecIsUppercaseH264ThenCopiesHighestRendition() {
        FFprobeResponse probe = probeWithVideo("H264", 1280, 720, 30.0);

        List<RenditionPlan> plan = ProcessingPlanner.makeProcessingPlan(probe, "/tmp/output");

        assertEquals(3, plan.size());
        assertEquals(RedintionMode.ENCODE, plan.get(0).videoRedintion.mode);
        assertEquals(RedintionMode.ENCODE, plan.get(1).videoRedintion.mode);
        assertEquals(RedintionMode.COPY, plan.get(2).videoRedintion.mode);
    }

    @Test
    void makeProcessingPlanWhenCodecIsNotH264ThenEncodesEveryRendition() {
        FFprobeResponse probe = probeWithVideo("hevc", 1920, 1080, 24.0);

        List<RenditionPlan> plan = ProcessingPlanner.makeProcessingPlan(probe, "/tmp/output");

        assertEquals(4, plan.size());
        assertTrue(plan.stream().allMatch(item -> item.videoRedintion.mode == RedintionMode.ENCODE));
    }

    @Test
    void makeProcessingPlanWhenStreamListHasNoVideoThenReturnsEmptyPlan() {
        FFprobeResponse probe = new FFprobeResponse();
        probe.format = formatWithFilename("source.mp4");
        probe.streams = new FFstream[] { new FFstream(1, "aac") };

        List<RenditionPlan> plan = ProcessingPlanner.makeProcessingPlan(probe, "/tmp/output");

        assertTrue(plan.isEmpty());
    }

    @Test
    void makeProcessingPlanWhenVideoHeightIsBelowCatalogMinimumThenReturnsEmptyPlan() {
        FFprobeResponse probe = probeWithVideo("h264", 320, 240, 25.0);

        List<RenditionPlan> plan = ProcessingPlanner.makeProcessingPlan(probe, "/tmp/output");

        assertTrue(plan.isEmpty());
    }

    @Test
    void makeProcessingPlanWhenProbeHasMultipleStreamsThenIncludesEachVideoStream() {
        FFprobeResponse probe = new FFprobeResponse();
        probe.format = formatWithFilename("source.mp4");
        probe.streams = new FFstream[] {
            new FFstream(0, "aac"),
            new FFVideoStream(1, "h264", new Resolution(1280, 720, 2500), 30.0, 2500),
            new FFVideoStream(2, "hevc", new Resolution(640, 360, 700), 30.0, 700)
        };

        List<RenditionPlan> plan = ProcessingPlanner.makeProcessingPlan(probe, "/tmp/output");

        assertEquals(4, plan.size());
        assertEquals("360p", plan.get(0).playlistPath);
        assertEquals("720p", plan.get(2).playlistPath);
        assertEquals("360p", plan.get(3).playlistPath);
    }

    private FFprobeResponse probeWithVideo(String codec, int width, int height, double frameRate) {
        FFprobeResponse probe = new FFprobeResponse();
        probe.format = formatWithFilename("source.mp4");
        probe.streams = new FFstream[] {
            new FFVideoStream(0, codec, new Resolution(width, height, 0), frameRate, 0)
        };
        return probe;
    }

    private FFformat formatWithFilename(String filename) {
        FFformat format = new FFformat();
        format.filename = filename;
        return format;
    }

    private void assertRendition(
        RenditionPlan rendition,
        String inputFile,
        String playlistPath,
        int width,
        int height,
        int bitRate,
        double frameRate,
        RedintionMode mode
    ) {
        assertEquals(inputFile, rendition.inputFile);
        assertEquals(playlistPath, rendition.playlistPath);
        assertEquals(width, rendition.videoRedintion.resolution.width);
        assertEquals(height, rendition.videoRedintion.resolution.height);
        assertEquals(bitRate, rendition.videoRedintion.resolution.bestBitrate);
        assertEquals(frameRate, rendition.videoRedintion.frameRate);
        assertEquals(mode, rendition.videoRedintion.mode);
    }
}
