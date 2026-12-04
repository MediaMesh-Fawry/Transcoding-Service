package com.fawry.transcoding.managers;

import java.util.List;

import com.fawry.transcoding.dtos.AudioRendition;
import com.fawry.transcoding.dtos.FFVideoStream;
import com.fawry.transcoding.dtos.FFprobeResponse;
import com.fawry.transcoding.dtos.FFstream;
import com.fawry.transcoding.dtos.RedintionMode;
import com.fawry.transcoding.dtos.RenditionPlan;
import com.fawry.transcoding.shared.data.Resolution;
import com.fawry.transcoding.shared.data.ResolutionList;
import com.fawry.transcoding.dtos.VideoRendition;

public class ProcessingPlanner {
    public static List<RenditionPlan> makeProcessingPlan(FFprobeResponse probeResponse, String sourceFile, String parentDir) {
        List<RenditionPlan> processingPlan = List.of();

        for (int i = 0; i < probeResponse.streams.length; i++) {
                FFstream stream = probeResponse.streams[i];
                if (stream instanceof FFVideoStream video) {
                    List<Resolution> resolutions = ResolutionList.getResolutions(0, video.resolution.height);
                    for (int j = 0; j < resolutions.size(); j++) {
                        Resolution resolution = resolutions.get(j);
                        processingPlan.add(new RenditionPlan(
                            sourceFile,
                            parentDir + "/video-" + resolution.height + ".mp4",
                            new VideoRendition(
                                video.codec == "h264" ? RedintionMode.COPY : RedintionMode.ENCODE,
                                video.codec, resolution, video.frameRate, video.bitRate),

                            new AudioRendition(RedintionMode.COPY)
                        ));
                    }
                }
            }

        return processingPlan;
    }
}
