package com.example.scheduler.repository;

import com.example.scheduler.domain.Job;
import com.example.scheduler.domain.JobStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Job> findTop50ByStatusAndRunAtLessThanEqualOrderByRunAtAsc(JobStatus status, Instant now);

    List<Job> findTop50ByStatusAndUpdatedAtBeforeOrderByUpdatedAtAsc(JobStatus status, Instant cutoff);

    Page<Job> findByStatus(JobStatus status, Pageable pageable);
}
