package com.shikhar.taskforge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class JobRequest {

    @NotBlank
    private String idempotencyKey;

    @NotBlank
    private String type;

    private String payload;

    @Min(1) @Max(10)
    private int priority = 5;

    private Instant scheduledFor;

    private Integer maxAttempts;
}
