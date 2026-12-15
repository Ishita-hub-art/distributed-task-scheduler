package com.example.scheduler.repository;

import com.example.scheduler.domain.JobExecution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface JobExecutionRepository extends JpaRepository<JobExecution, UUID> {
    List<JobExecution> findByJobIdOrderByStartedAtDesc(UUID jobId);
}
