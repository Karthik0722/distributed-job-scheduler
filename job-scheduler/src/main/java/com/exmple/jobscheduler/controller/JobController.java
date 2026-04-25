package com.example.jobscheduler.controller;

import com.example.jobscheduler.dto.*;
import com.example.jobscheduler.entity.Job;
import com.example.jobscheduler.service.JobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/jobs")
@RequiredArgsConstructor
@Tag(name = "Job Management", description = "APIs for managing scheduled jobs")
public class JobController {

    private final JobService jobService;

    @PostMapping
    @Operation(summary = "Create a new job", description = "Creates a CRON or ONE_TIME job")
    public ResponseEntity<JobResponseDto> createJob(@Valid @RequestBody JobRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.createJob(dto));
    }

    @GetMapping
    @Operation(summary = "List all jobs", description = "Returns all jobs, optionally filtered by status")
    public ResponseEntity<List<JobResponseDto>> getAllJobs(
            @Parameter(description = "Filter by status: ACTIVE, PAUSED, COMPLETED, FAILED")
            @RequestParam(required = false) Job.JobStatus status) {
        if (status != null) {
            return ResponseEntity.ok(jobService.getJobsByStatus(status));
        }
        return ResponseEntity.ok(jobService.getAllJobs());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get job by ID")
    public ResponseEntity<JobResponseDto> getJobById(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.getJobById(id));
    }

    @PutMapping("/{id}/pause")
    @Operation(summary = "Pause an active job")
    public ResponseEntity<JobResponseDto> pauseJob(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.pauseJob(id));
    }

    @PutMapping("/{id}/resume")
    @Operation(summary = "Resume a paused job")
    public ResponseEntity<JobResponseDto> resumeJob(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.resumeJob(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a job (only if not running)")
    public ResponseEntity<Void> deleteJob(@PathVariable Long id) {
        jobService.deleteJob(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/executions")
    @Operation(summary = "Get paginated execution history for a job")
    public ResponseEntity<Page<JobExecutionDto>> getExecutionHistory(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(jobService.getExecutionHistory(id, pageable));
    }

    @GetMapping("/{id}/executions/recent")
    @Operation(summary = "Get last 10 executions for a job")
    public ResponseEntity<List<JobExecutionDto>> getRecentExecutions(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.getRecentExecutions(id));
    }
}
