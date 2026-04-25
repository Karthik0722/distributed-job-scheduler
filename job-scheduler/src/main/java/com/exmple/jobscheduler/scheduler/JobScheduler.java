package com.example.jobscheduler.scheduler;

import com.example.jobscheduler.entity.Job;
import com.example.jobscheduler.repository.JobRepository;
import com.example.jobscheduler.service.JobExecutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class JobScheduler {

    private final JobRepository jobRepository;
    private final JobExecutionService jobExecutionService;

    // Thread pool for concurrent job execution
    private final ExecutorService executorService = Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors() * 2
    );

    @Scheduled(fixedDelay = 5000, initialDelay = 2000)
    public void pollAndExecuteJobs() {
        LocalDateTime now = LocalDateTime.now();
        log.debug("Scheduler tick at {}", now);

        List<Job> eligibleJobs = new ArrayList<>();
        eligibleJobs.addAll(jobRepository.findEligibleCronJobs(now));
        eligibleJobs.addAll(jobRepository.findEligibleOneTimeJobs(now));

        if (!eligibleJobs.isEmpty()) {
            log.info("Found {} eligible job(s) to execute", eligibleJobs.size());
            for (Job job : eligibleJobs) {
                executorService.submit(() -> {
                    try {
                        jobExecutionService.executeJob(job);
                    } catch (Exception e) {
                        log.error("Unhandled error executing job id={}: {}", job.getId(), e.getMessage(), e);
                    }
                });
            }
        }
    }

    @Scheduled(fixedDelay = 30000, initialDelay = 15000)
    public void retryFailedJobs() {
        List<Job> retryJobs = jobRepository.findJobsEligibleForRetry();
        if (!retryJobs.isEmpty()) {
            log.info("Found {} job(s) eligible for retry", retryJobs.size());
            for (Job job : retryJobs) {
                executorService.submit(() -> {
                    try {
                        jobExecutionService.executeJob(job);
                    } catch (Exception e) {
                        log.error("Error during retry of job id={}: {}", job.getId(), e.getMessage(), e);
                    }
                });
            }
        }
    }

    public void shutdown() {
        log.info("Shutting down JobScheduler executor...");
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
