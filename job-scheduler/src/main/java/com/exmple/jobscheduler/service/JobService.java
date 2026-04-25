package com.example.jobscheduler.service;

import com.example.jobscheduler.dto.*;
import com.example.jobscheduler.entity.Job;
import com.example.jobscheduler.entity.JobExecution;
import com.example.jobscheduler.repository.JobExecutionRepository;
import com.example.jobscheduler.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobService {

    private final JobRepository jobRepository;
    private final JobExecutionRepository jobExecutionRepository;
    private final JobHandlerRegistry handlerRegistry;

    @Transactional
    public JobResponseDto createJob(JobRequestDto dto) {
        validateJobRequest(dto);

        if (jobRepository.findByName(dto.getName()).isPresent()) {
            throw new IllegalArgumentException("Job with name '" + dto.getName() + "' already exists");
        }

        Job job = Job.builder()
                .name(dto.getName())
                .description(dto.getDescription())
                .jobType(dto.getJobType())
                .cronExpression(dto.getCronExpression())
                .scheduledAt(dto.getScheduledAt())
                .jobClass(dto.getJobClass())
                .jobParams(dto.getJobParams())
                .maxRetries(dto.getMaxRetries())
                .status(Job.JobStatus.ACTIVE)
                .build();

        // Compute initial nextRunAt
        if (dto.getJobType() == Job.JobType.CRON) {
            job.setNextRunAt(computeNextRun(dto.getCronExpression()));
        } else {
            job.setNextRunAt(dto.getScheduledAt());
        }

        Job saved = jobRepository.save(job);
        log.info("Created job: id={}, name={}, type={}", saved.getId(), saved.getName(), saved.getJobType());
        return JobResponseDto.from(saved);
    }

    @Transactional
    public JobResponseDto pauseJob(Long id) {
        Job job = findJobOrThrow(id);
        if (job.getStatus() != Job.JobStatus.ACTIVE) {
            throw new IllegalStateException("Only ACTIVE jobs can be paused");
        }
        job.setStatus(Job.JobStatus.PAUSED);
        log.info("Paused job: id={}, name={}", id, job.getName());
        return JobResponseDto.from(jobRepository.save(job));
    }

    @Transactional
    public JobResponseDto resumeJob(Long id) {
        Job job = findJobOrThrow(id);
        if (job.getStatus() != Job.JobStatus.PAUSED) {
            throw new IllegalStateException("Only PAUSED jobs can be resumed");
        }
        job.setStatus(Job.JobStatus.ACTIVE);
        job.setRetryCount(0);

        // Recompute next run
        if (job.getJobType() == Job.JobType.CRON) {
            job.setNextRunAt(computeNextRun(job.getCronExpression()));
        }
        log.info("Resumed job: id={}, name={}", id, job.getName());
        return JobResponseDto.from(jobRepository.save(job));
    }

    @Transactional
    public void deleteJob(Long id) {
        Job job = findJobOrThrow(id);
        if (job.isRunning()) {
            throw new IllegalStateException("Cannot delete a running job");
        }
        jobRepository.delete(job);
        log.info("Deleted job: id={}, name={}", id, job.getName());
    }

    @Transactional(readOnly = true)
    public List<JobResponseDto> getAllJobs() {
        return jobRepository.findAll().stream()
                .map(JobResponseDto::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<JobResponseDto> getJobsByStatus(Job.JobStatus status) {
        return jobRepository.findAllByStatus(status).stream()
                .map(JobResponseDto::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public JobResponseDto getJobById(Long id) {
        return JobResponseDto.from(findJobOrThrow(id));
    }

    @Transactional(readOnly = true)
    public Page<JobExecutionDto> getExecutionHistory(Long jobId, Pageable pageable) {
        findJobOrThrow(jobId); // ensure job exists
        return jobExecutionRepository.findByJobIdOrderByCreatedAtDesc(jobId, pageable)
                .map(JobExecutionDto::from);
    }

    @Transactional(readOnly = true)
    public List<JobExecutionDto> getRecentExecutions(Long jobId) {
        findJobOrThrow(jobId);
        return jobExecutionRepository.findTop10ByJobIdOrderByCreatedAtDesc(jobId)
                .stream().map(JobExecutionDto::from).collect(Collectors.toList());
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Job findJobOrThrow(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job not found with id: " + id));
    }

    private void validateJobRequest(JobRequestDto dto) {
        if (!handlerRegistry.hasHandler(dto.getJobClass())) {
            throw new IllegalArgumentException("Unknown job handler: " + dto.getJobClass());
        }
        if (dto.getJobType() == Job.JobType.CRON) {
            if (dto.getCronExpression() == null || dto.getCronExpression().isBlank()) {
                throw new IllegalArgumentException("cronExpression is required for CRON jobs");
            }
            try {
                CronExpression.parse(dto.getCronExpression());
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid cron expression: " + dto.getCronExpression());
            }
        } else if (dto.getJobType() == Job.JobType.ONE_TIME) {
            if (dto.getScheduledAt() == null) {
                throw new IllegalArgumentException("scheduledAt is required for ONE_TIME jobs");
            }
            if (dto.getScheduledAt().isBefore(LocalDateTime.now())) {
                throw new IllegalArgumentException("scheduledAt must be in the future");
            }
        }
    }

    public static LocalDateTime computeNextRun(String cronExpression) {
        CronExpression cron = CronExpression.parse(cronExpression);
        return cron.next(LocalDateTime.now());
    }
}
