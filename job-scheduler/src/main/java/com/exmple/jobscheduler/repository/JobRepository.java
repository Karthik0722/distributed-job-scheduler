package com.example.jobscheduler.repository;

import com.example.jobscheduler.entity.Job;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    Optional<Job> findByName(String name);

    // Fetch eligible CRON jobs: active, not running, next_run_at <= now
    @Query("""
        SELECT j FROM Job j
        WHERE j.status = 'ACTIVE'
          AND j.jobType = 'CRON'
          AND j.running = false
          AND j.nextRunAt <= :now
        """)
    List<Job> findEligibleCronJobs(@Param("now") LocalDateTime now);

    // Fetch eligible ONE_TIME jobs: active, not running, scheduledAt <= now
    @Query("""
        SELECT j FROM Job j
        WHERE j.status = 'ACTIVE'
          AND j.jobType = 'ONE_TIME'
          AND j.running = false
          AND j.scheduledAt <= :now
        """)
    List<Job> findEligibleOneTimeJobs(@Param("now") LocalDateTime now);

    // Pessimistic lock to prevent duplicate execution (selected by scheduler only)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT j FROM Job j WHERE j.id = :id")
    Optional<Job> findByIdWithLock(@Param("id") Long id);

    // Jobs eligible for retry: failed, retryCount < maxRetries, not running
    @Query("""
        SELECT j FROM Job j
        WHERE j.status = 'FAILED'
          AND j.retryCount < j.maxRetries
          AND j.running = false
        """)
    List<Job> findJobsEligibleForRetry();

    List<Job> findAllByStatus(Job.JobStatus status);
}
