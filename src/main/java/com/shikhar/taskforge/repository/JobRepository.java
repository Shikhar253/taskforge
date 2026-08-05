package com.shikhar.taskforge.repository;

import com.shikhar.taskforge.model.Job;
import com.shikhar.taskforge.model.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID> {
    Optional<Job> findByIdempotencyKey(String idempotencyKey);

    List<Job> findByStatusAndScheduledForLessThanEqual(JobStatus status, Instant now);

    List<Job> findByStatus(JobStatus status);
}
