package com.example.jobscheduler.dto;

import com.example.jobscheduler.entity.JobExecution;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Job execution history record")
public class JobExecutionDto {
    private Long id;
    private Long jobId;
    private String jobName;
    private JobExecution.ExecutionStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;
    private Long durationMs;
    private String errorMessage;
    private int retryAttempt;
    private LocalDateTime createdAt;

    public static JobExecutionDto from(JobExecution exec) {
        return JobExecutionDto.builder()
                .id(exec.getId())
                .jobId(exec.getJob().getId())
                .jobName(exec.getJob().getName())
                .status(exec.getStatus())
                .startedAt(exec.getStartedAt())
                .finishedAt(exec.getFinishedAt())
                .durationMs(exec.getDurationMs())
                .errorMessage(exec.getErrorMessage())
                .retryAttempt(exec.getRetryAttempt())
                .createdAt(exec.getCreatedAt())
                .build();
    }
}
