package com.shikhar.taskforge.controller;

import com.shikhar.taskforge.dto.JobRequest;
import com.shikhar.taskforge.dto.JobResponse;
import com.shikhar.taskforge.model.Job;
import com.shikhar.taskforge.model.JobStatus;
import com.shikhar.taskforge.service.JobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;

    @PostMapping
    public ResponseEntity<JobResponse> submit(@Valid @RequestBody JobRequest request) {
        Job job = jobService.submit(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(new JobResponse(job));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResponse> get(@PathVariable UUID id) {
        return jobService.get(id)
                .map(job -> ResponseEntity.ok(new JobResponse(job)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<JobResponse> list(@RequestParam(required = false) JobStatus status) {
        JobStatus target = status != null ? status : JobStatus.PENDING;
        return jobService.listByStatus(target).stream().map(JobResponse::new).collect(Collectors.toList());
    }
}
