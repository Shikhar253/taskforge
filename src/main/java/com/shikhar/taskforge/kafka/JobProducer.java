package com.shikhar.taskforge.kafka;

import com.shikhar.taskforge.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Publishes job IDs onto the work queue. We publish only the ID (not the full
 * payload) so consumers always read current state from Postgres - avoids
 * stale-payload bugs if a job is updated after being queued.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JobProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;

    public void publish(UUID jobId) {
        // Key by jobId so retries of the same job land on the same partition,
        // preserving per-job ordering.
        kafkaTemplate.send(KafkaConfig.JOBS_TOPIC, jobId.toString(), jobId.toString());
        log.info("Published job {} to {}", jobId, KafkaConfig.JOBS_TOPIC);
    }

    public void publishToDlq(UUID jobId, String reason) {
        kafkaTemplate.send(KafkaConfig.JOBS_DLQ_TOPIC, jobId.toString(), reason);
        log.warn("Job {} sent to DLQ: {}", jobId, reason);
    }
}
