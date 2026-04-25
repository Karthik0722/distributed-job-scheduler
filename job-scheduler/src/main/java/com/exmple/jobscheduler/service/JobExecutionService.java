package com.example.jobscheduler.service;

import com.example.jobscheduler.entity.Job;
import com.example.jobscheduler.entity.JobExecution;
import com.example.jobscheduler.repository.JobExecutionRepository;
import com.example.jobscheduler.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobExecutionService {

    private final JobRepository jobRepository;
    private final JobExecutionRepository jobExecutionRepository;
    private final JobHandlerRegistry handlerRegistry;

    /**
     * Core execution method — called from the scheduler thread pool.
     * Uses a NEW transaction so lock/state changes are visible immediately.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void executeJob(Job job) {
        // Re-fetch with pessimistic lock to prevent concurrent execution
        Job lockedJob = jobRepository.findByIdWithLock(job.getId()).orElse(null);
        if (lockedJob == null || lockedJob.isRunning() || lockedJob.getStatus() != Job.JobStatus.ACTIVE) {
            log.warn("Job skipped (already running or not active): id={}, name={}", job.getId(), job.getName());
            return;
        }

        // Mark as running
        lockedJob.setRunning(true);
        lockedJob.setLastRunAt(LocalDateTime.now());
        jobRepository.save(lockedJob);

        JobExecution execution = JobExecution.builder()
                .job(lockedJob)
                .status(JobExecution.ExecutionStatus.RUNNING)
                .startedAt(LocalDateTime.now())
                .retryAttempt(lockedJob.getRetryCount())
                .build();
        execution = jobExecutionRepository.save(execution);

        long startMs = System.currentTimeMillis();

        try {
            log.info("▶ Starting job: id={}, name={}, attempt={}/{}",
                    lockedJob.getId(), lockedJob.getName(),
                    lockedJob.getRetryCount(), lockedJob.getMaxRetries());

            handlerRegistry.getHandler(lockedJob.getJobClass()).execute(lockedJob.getJobParams());

            long durationMs = System.currentTimeMillis() - startMs;
            log.info("✔ Job succeeded: id={}, name={}, duration={}ms",
                    lockedJob.getId(), lockedJob.getName(), durationMs);

            // Update execution record
            execution.setStatus(JobExecution.ExecutionStatus.SUCCESS);
            execution.setFinishedAt(LocalDateTime.now());
            execution.setDurationMs(durationMs);
            jobExecutionRepository.save(execution);

            // Reset retry counter, update next run
            lockedJob.setRetryCount(0);
            lockedJob.setRunning(false);

            if (lockedJob.getJobType() == Job.JobType.CRON) {
                LocalDateTime nextRun = computeNextRun(lockedJob.getCronExpression());
                lockedJob.setNextRunAt(nextRun);
                log.info("Next run scheduled for job '{}' at {}", lockedJob.getName(), nextRun);
            } else {
                // ONE_TIME job done — mark completed
                lockedJob.setStatus(Job.JobStatus.COMPLETED);
            }

        } catch (Exception ex) {
            long durationMs = System.currentTimeMillis() - startMs;
            log.error("✘ Job failed: id={}, name={}, error={}", lockedJob.getId(), lockedJob.getName(), ex.getMessage(), ex);

            execution.setStatus(JobExecution.ExecutionStatus.FAILED);
            execution.setFinishedAt(LocalDateTime.now());
            execution.setDurationMs(durationMs);
            execution.setErrorMessage(ex.getMessage());
            jobExecutionRepository.save(execution);

            lockedJob.setFailureCount(lockedJob.getFailureCount() + 1);
            lockedJob.setRunning(false);

            if (lockedJob.getRetryCount() < lockedJob.getMaxRetries()) {
                lockedJob.setRetryCount(lockedJob.getRetryCount() + 1);
                lockedJob.setStatus(Job.JobStatus.ACTIVE); // will be picked up again
                log.warn("Job '{}' queued for retry {}/{}", lockedJob.getName(),
                        lockedJob.getRetryCount(), lockedJob.getMaxRetries());
            } else {
                lockedJob.setStatus(Job.JobStatus.FAILED);
                log.error("Job '{}' permanently failed after {} retries", lockedJob.getName(), lockedJob.getMaxRetries());
            }
        }

        jobRepository.save(lockedJob);
    }

    private LocalDateTime computeNextRun(String cronExpression) {
        return CronExpression.parse(cronExpression).next(LocalDateTime.now());
    }
}
