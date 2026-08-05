package com.shikhar.taskforge.service;

import com.shikhar.taskforge.dto.JobRequest;
import com.shikhar.taskforge.kafka.JobProducer;
import com.shikhar.taskforge.model.Job;
import com.shikhar.taskforge.model.JobStatus;
import com.shikhar.taskforge.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobService {

    private final JobRepository jobRepository;
    private final JobProducer jobProducer;

    /**
     * Submits a job. If a job with the same idempotency key already exists,
     * the existing job is returned instead of creating a duplicate - this is
     * what lets API clients safely retry a submission after a timeout.
     */
    public Job submit(JobRequest request) {
        Optional<Job> existing = jobRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existing.isPresent()) {
            log.info("Idempotent replay for key {} -> job {}", request.getIdempotencyKey(), existing.get().getId());
            return existing.get();
        }

        Job job = new Job();
        job.setIdempotencyKey(request.getIdempotencyKey());
        job.setType(request.getType());
        job.setPayload(request.getPayload());
        job.setPriority(request.getPriority());
        if (request.getMaxAttempts() != null) {
            job.setMaxAttempts(request.getMaxAttempts());
        }

        if (request.getScheduledFor() != null && request.getScheduledFor().isAfter(Instant.now())) {
            job.setScheduledFor(request.getScheduledFor());
            job.setStatus(JobStatus.SCHEDULED);
        } else {
            job.setStatus(JobStatus.PENDING);
        }

        job = jobRepository.save(job);

        if (job.getStatus() == JobStatus.PENDING) {
            jobProducer.publish(job.getId());
        }
        return job;
    }

    public Optional<Job> get(UUID id) {
        return jobRepository.findById(id);
    }

    public List<Job> listByStatus(JobStatus status) {
        return jobRepository.findByStatus(status);
    }

    /** Called by the scheduler to promote due SCHEDULED jobs onto the queue. */
    public void promoteDueScheduledJobs() {
        List<Job> due = jobRepository.findByStatusAndScheduledForLessThanEqual(JobStatus.SCHEDULED, Instant.now());
        for (Job job : due) {
            job.setStatus(JobStatus.PENDING);
            jobRepository.save(job);
            jobProducer.publish(job.getId());
        }
    }

    public void markInProgress(Job job) {
        job.setStatus(JobStatus.IN_PROGRESS);
        job.setAttemptCount(job.getAttemptCount() + 1);
        jobRepository.save(job);
    }

    public void markSucceeded(Job job) {
        job.setStatus(JobStatus.SUCCEEDED);
        job.setLastError(null);
        jobRepository.save(job);
    }

    /**
     * Handles a failed execution attempt. If attempts remain, the job is
     * requeued with an exponential backoff delay; otherwise it is dead-lettered.
     */
    public void handleFailure(Job job, String errorMessage) {
        job.setLastError(errorMessage);

        if (job.getAttemptCount() >= job.getMaxAttempts()) {
            job.setStatus(JobStatus.DEAD_LETTERED);
            jobRepository.save(job);
            jobProducer.publishToDlq(job.getId(), errorMessage);
            return;
        }

        long backoffSeconds = (long) Math.pow(2, job.getAttemptCount()); // 2s, 4s, 8s, 16s...
        job.setScheduledFor(Instant.now().plusSeconds(backoffSeconds));
        job.setStatus(JobStatus.SCHEDULED);
        jobRepository.save(job);
        log.info("Job {} failed (attempt {}/{}), retrying in {}s", job.getId(), job.getAttemptCount(),
                job.getMaxAttempts(), backoffSeconds);
    }
}
