package com.fawry.transcoding.services;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.fawry.transcoding.models.TranscodingJob;
import com.fawry.transcoding.repositories.HeartbeatRepository;
import com.fawry.transcoding.repositories.JobClaimRepository;

import jakarta.transaction.Transactional;

@Service 
public class JobExecutionService {
    private final JobClaimRepository jobClaimRepository;
    private final HeartbeatRepository heartbeatRepository;

    public JobExecutionService(
        JobClaimRepository jobClaimRepository,
        HeartbeatRepository heartbeatRepository
    ) {
        this.jobClaimRepository = jobClaimRepository;
        this.heartbeatRepository = heartbeatRepository;
    }

    public Optional<TranscodingJob> claim(String workerId, int leaseSeconds) {
        return jobClaimRepository.claimNextJob(workerId, leaseSeconds);
    }

    @Transactional 
    public boolean heartbeat(UUID jobId, String workerId, UUID leaseToken, int leaseSeconds) {
        return heartbeatRepository.renewLease(jobId, workerId, leaseToken, leaseSeconds) == 1;
    }

    @Transactional 
    public boolean complete(UUID jobId, String workerId, UUID leaseToken) {
        return heartbeatRepository.completeJob(jobId, workerId, leaseToken) == 1;
    }
}
