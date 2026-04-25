package com.example.jobscheduler.repository;

import com.example.jobscheduler.entity.JobExecution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JobExecutionRepository extends JpaRepository<JobExecution, Long> {

    Page<JobExecution> findByJobIdOrderByCreatedAtDesc(Long jobId, Pageable pageable);

    List<JobExecution> findTop10ByJobIdOrderByCreatedAtDesc(Long jobId);

    @Query("""
        SELECT e FROM JobExecution e
        WHERE e.job.id = :jobId AND e.status = :status
        ORDER BY e.createdAt DESC
        """)
    List<JobExecution> findByJobIdAndStatus(@Param("jobId") Long jobId,
                                            @Param("status") JobExecution.ExecutionStatus status);

    long countByJobIdAndStatus(Long jobId, JobExecution.ExecutionStatus status);
}
