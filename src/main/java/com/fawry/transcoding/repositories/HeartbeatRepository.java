package com.fawry.transcoding.repositories;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fawry.transcoding.models.TranscodingJob;

public interface HeartbeatRepository extends JpaRepository<TranscodingJob, UUID> {
    @Modifying 
    @Query (value = """
        UPDATE transcoding_jobs
        SET
            lease_until = NOW() + make_interval(secs => :leaseSeconds),
            updated_at = NOW()

        WHERE id = :jobId
            AND status = 'PROCESSING'
            AND worker_id = :workerId
            AND lease_token = :leaseToken
            AND lease_until > NOW()
        """, nativeQuery = true)
    public int renewLease(
        @Param ("jobId") UUID jobId, 
        @Param ("workerId") String workerId, 
        @Param ("leaseToken") UUID leaseToken, 
        @Param ("leaseSeconds") int leaseSeconds);

        
    @Modifying
    @Query(value = """
        UPDATE transcoding_jobs
        SET
            status = 'COMPLETED',
            worker_id = NULL,
            lease_until = NULL,
            lease_token = NULL,
            updated_at = NOW()
        WHERE id = :jobId
        AND status = 'PROCESSING'
        AND worker_id = :workerId
        AND lease_token = :leaseToken
        AND lease_until > NOW()
        """, nativeQuery = true)
    int completeJob(
        @Param("jobId") UUID jobId,
        @Param("workerId") String workerId,
        @Param("leaseToken") UUID leaseToken
    );
}
