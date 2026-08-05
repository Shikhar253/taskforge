package com.shikhar.taskforge.dto;

import com.shikhar.taskforge.model.Job;
import com.shikhar.taskforge.model.JobStatus;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
public class JobResponse {
    private final UUID id;
    private final String idempotencyKey;
    private final String type;
    private final JobStatus status;
    private final int attemptCount;
    private final int maxAttempts;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final String lastError;

    public JobResponse(Job job) {
        this.id = job.getId();
        this.idempotencyKey = job.getIdempotencyKey();
        this.type = job.getType();
        this.status = job.getStatus();
        this.attemptCount = job.getAttemptCount();
        this.maxAttempts = job.getMaxAttempts();
        this.createdAt = job.getCreatedAt();
        this.updatedAt = job.getUpdatedAt();
        this.lastError = job.getLastError();
    }
}
