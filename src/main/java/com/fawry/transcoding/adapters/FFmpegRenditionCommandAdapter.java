package com.fawry.transcoding.adapters;
import com.fawry.transcoding.dtos.RedintionMode;
import com.fawry.transcoding.models.RenditionPlan;

public class FFmpegRenditionCommandAdapter {
    public static String toCommand(RenditionPlan plan) {
        StringBuilder command = new StringBuilder("ffmpeg -y -i ");
        command.append(plan.inputFile);
        command.append(" -map 0:v:0 -map 0:a:0 ");

        if (plan.videoRedintion.mode == RedintionMode.ENCODE) {
            command.append(" -c:v ");
            command.append(plan.videoRedintion.codec);
            command.append(" -vf \"scale=-2:");
            command.append(plan.videoRedintion.resolution.height);
            command.append(" -b:v ");
            command.append(plan.videoRedintion.bitRate);
            command.append(" -maxrate 2675k");
            command.append(" -bufsize 5000k");

        } else if (plan.videoRedintion.mode == RedintionMode.COPY) {
            command.append("-c:v copy ");
        }

        command.append(" -force_key_frames \"expr:gte(t,n_forced*2)\"");

        if (plan.audioStream.mode == RedintionMode.ENCODE) {
            command.append(" -c:a ");
            command.append(plan.audioStream.codec);
            command.append(" -b:a ");
            command.append(plan.audioStream.bitRate);

        } else if (plan.audioStream.mode == RedintionMode.COPY) {
            command.append("-c:a copy ");
        }

        command.append(" -hls_time 6 -hls_playlist_type vod -hls_flags independant_segments+tempfile");
        command.append(" -hls_segment_filename " + plan.playlistPath + "/segment-%03d.ts");
        command.append(String.format(" %s/playlist.m3u8", plan.playlistPath));

        return command.toString();
    }
}
