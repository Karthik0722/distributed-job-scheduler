package com.example.jobscheduler.dto;

import com.example.jobscheduler.entity.Job;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Response DTO for Job details")
public class JobResponseDto {
    private Long id;
    private String name;
    private String description;
    private Job.JobType jobType;
    private String cronExpression;
    private LocalDateTime scheduledAt;
    private LocalDateTime nextRunAt;
    private Job.JobStatus status;
    private boolean running;
    private int retryCount;
    private int maxRetries;
    private int failureCount;
    private String jobClass;
    private String jobParams;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime lastRunAt;

    public static JobResponseDto from(Job job) {
        return JobResponseDto.builder()
                .id(job.getId())
                .name(job.getName())
                .description(job.getDescription())
                .jobType(job.getJobType())
                .cronExpression(job.getCronExpression())
                .scheduledAt(job.getScheduledAt())
                .nextRunAt(job.getNextRunAt())
                .status(job.getStatus())
                .running(job.isRunning())
                .retryCount(job.getRetryCount())
                .maxRetries(job.getMaxRetries())
                .failureCount(job.getFailureCount())
                .jobClass(job.getJobClass())
                .jobParams(job.getJobParams())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .lastRunAt(job.getLastRunAt())
                .build();
    }
}
