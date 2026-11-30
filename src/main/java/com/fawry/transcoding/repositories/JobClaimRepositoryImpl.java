package com.fawry.transcoding.repositories;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Repository;

import com.fawry.transcoding.models.TranscodingJob;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

@Repository
public class JobClaimRepositoryImpl implements JobClaimRepository {
    @PersistenceContext 
    private EntityManager entityManager;

    @Override
    @Transactional
    public Optional<TranscodingJob> claimNextJob(String workerId, int leaseDurationSeconds) {
        UUID leaseToken = UUID.randomUUID();

        String sql = """
            WITH candidate AS (
                SELECT id
                FROM transcoding_jobs
                WHERE status = 'PENDING' OR (status = 'PROCESSING' AND lease_until <= NOW())
                ORDER BY created_at ASC
                LIMIT 1
                FOR UPDATE SKIP LOCKED
            )

            UPDATE transcoding_jobs as job
            SET 
                status = 'PROCESSING',
                worker_id = :workerId,
                lease_until = NOW() + make_interval(secs => :leaseSeconds),
                lease_token = :leaseToken,
                attempts = attempts + 1,
                updated_at = NOW()
            FROM candidate
            WHERE job.id = candidate.id
            RETURNING job.*
        """;

        List<TranscodingJob> results = entityManager.createNativeQuery(sql, TranscodingJob.class)
            .setParameter("workerId", workerId)
            .setParameter("leaseSeconds", leaseDurationSeconds)
            .setParameter("leaseToken", leaseToken)
            .getResultList();
        return results.stream().findFirst();
    }
}