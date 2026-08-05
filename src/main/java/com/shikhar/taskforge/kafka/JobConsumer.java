package com.shikhar.taskforge.kafka;

import com.shikhar.taskforge.config.KafkaConfig;
import com.shikhar.taskforge.model.Job;
import com.shikhar.taskforge.model.JobStatus;
import com.shikhar.taskforge.repository.JobRepository;
import com.shikhar.taskforge.service.JobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Consumes job IDs off the work queue and executes them.
 *
 * A short-lived Redis lock (SET NX PX) guards each job so that if two
 * consumer instances happen to receive the same job (e.g. during a rebalance)
 * only one actually executes it - Kafka partitioning avoids this in the
 * common case, but the lock makes the guarantee explicit rather than implicit.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JobConsumer {

    private final JobRepository jobRepository;
    private final JobService jobService;
    private final StringRedisTemplate redisTemplate;

    private static final Duration LOCK_TTL = Duration.ofSeconds(30);

    @KafkaListener(topics = KafkaConfig.JOBS_TOPIC, groupId = "taskforge-workers")
    public void onMessage(String jobIdRaw) {
        UUID jobId = UUID.fromString(jobIdRaw);
        String lockKey = "lock:job:" + jobId;

        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(lockKey, "1", LOCK_TTL);
        if (Boolean.FALSE.equals(acquired)) {
            log.info("Job {} already being processed elsewhere, skipping", jobId);
            return;
        }

        try {
            Optional<Job> maybeJob = jobRepository.findById(jobId);
            if (maybeJob.isEmpty()) {
                log.warn("Job {} not found, dropping message", jobId);
                return;
            }

            Job job = maybeJob.get();
            if (job.getStatus() == JobStatus.SUCCEEDED || job.getStatus() == JobStatus.DEAD_LETTERED) {
                return; // already terminal, nothing to do
            }

            jobService.markInProgress(job);
            execute(job);
            jobService.markSucceeded(job);
        } catch (Exception e) {
            jobRepository.findById(jobId).ifPresent(job -> jobService.handleFailure(job, e.getMessage()));
        } finally {
            redisTemplate.delete(lockKey);
        }
    }

    /**
     * Placeholder execution logic - swap this for real work (send email,
     * call a downstream API, crunch a report, etc.). Kept generic so the
     * type field in the payload can route to different handlers.
     */
    private void execute(Job job) throws Exception {
        log.info("Executing job {} of type {}", job.getId(), job.getType());
        // Simulated failure injection for demo purposes: types starting with
        // "flaky-" fail ~40% of the time so you can watch retry + DLQ behavior.
        if (job.getType().startsWith("flaky-") && Math.random() < 0.4) {
            throw new RuntimeException("Simulated transient failure for " + job.getType());
        }
        Thread.sleep(200); // simulate work
    }
}
