package com.fawry.transcoding.services;

import org.springframework.stereotype.Service;

import com.fawry.transcoding.events.ProcessEvent;
import com.fawry.transcoding.models.TranscodingJob;
import com.fawry.transcoding.repositories.TranscodingJobRepository;
import com.fawry.transcoding.shared.exceptions.BadRequestException;

import jakarta.transaction.Transactional;

@Service 
public class JobService {
    private final TranscodingJobRepository jobRepository;

    public JobService(TranscodingJobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Transactional 
    public void handle(ProcessEvent event) {
        boolean exists = jobRepository.existsByEventId(event.eventId);
        if (!exists) {
            jobRepository.save(new TranscodingJob(event.eventId, event.mediaId, event.location));
        }
        else {
            throw new BadRequestException(String.format("Job %s already exists", event.eventId));
        }
    }
}
