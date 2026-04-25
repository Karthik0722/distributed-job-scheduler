package com.example.jobscheduler.dto;

import com.example.jobscheduler.entity.Job;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request DTO for creating or updating a Job")
public class JobRequestDto {

    @NotBlank(message = "Job name is required")
    @Size(max = 100)
    @Schema(description = "Unique name for the job", example = "daily-report-job")
    private String name;

    @Size(max = 500)
    @Schema(description = "Optional description", example = "Generates daily sales report")
    private String description;

    @NotNull(message = "Job type is required")
    @Schema(description = "Type: CRON or ONE_TIME", example = "CRON")
    private Job.JobType jobType;

    @Schema(description = "Cron expression (required for CRON type)", example = "0 0 * * * ?")
    private String cronExpression;

    @Schema(description = "Scheduled run time (required for ONE_TIME type)", example = "2025-06-01T10:00:00")
    private LocalDateTime scheduledAt;

    @NotBlank(message = "Job class/handler key is required")
    @Schema(description = "Logical handler key registered in the system", example = "SAMPLE_JOB")
    private String jobClass;

    @Schema(description = "JSON parameters for the job", example = "{\"reportType\":\"DAILY\"}")
    private String jobParams;

    @Min(0) @Max(10)
    @Builder.Default
    @Schema(description = "Maximum retry attempts on failure", example = "3")
    private int maxRetries = 3;
}
