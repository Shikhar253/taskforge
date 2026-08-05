package com.shikhar.taskforge.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ScheduledJobPromoter {

    private final JobService jobService;

    // Every 5s, move SCHEDULED jobs whose time has come (including retry
    // backoffs) back onto the Kafka queue.
    @Scheduled(fixedDelay = 5000)
    public void promote() {
        jobService.promoteDueScheduledJobs();
    }
}
