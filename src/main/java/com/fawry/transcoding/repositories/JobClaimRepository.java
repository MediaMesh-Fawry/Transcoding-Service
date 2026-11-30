package com.fawry.transcoding.repositories;

import java.util.Optional;

import com.fawry.transcoding.models.TranscodingJob;

public interface JobClaimRepository {
    Optional<TranscodingJob> claimNextJob(String workerId, int leaseDurationSeconds);
}