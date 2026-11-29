package com.fawry.transcoding.repositories;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.fawry.transcoding.models.TranscodingJob;

public interface TranscodingJobRepository extends JpaRepository<TranscodingJob, UUID> {
    public boolean existsByEventId(UUID eventId);
}
