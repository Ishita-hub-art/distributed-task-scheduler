package com.example.scheduler.service;

import com.example.scheduler.api.dto.CreateJobRequest;
import com.example.scheduler.api.dto.ExecutionResponse;
import com.example.scheduler.api.dto.JobResponse;
import com.example.scheduler.domain.Job;
import com.example.scheduler.domain.JobStatus;
import com.example.scheduler.domain.ScheduleType;
import com.example.scheduler.repository.JobExecutionRepository;
import com.example.scheduler.repository.JobRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final JobExecutionRepository executionRepository;

    public JobService(JobRepository jobRepository, JobExecutionRepository executionRepository) {
        this.jobRepository = jobRepository;
        this.executionRepository = executionRepository;
    }

    @Transactional
    public JobResponse create(CreateJobRequest request) {
        ScheduleType type = request.scheduleType() == null ? ScheduleType.IMMEDIATE : request.scheduleType();
        Job job = new Job();
        job.setName(request.name());
        job.setPayload(request.payload());
        job.setScheduleType(type);
        job.setCronExpression(request.cronExpression());
        job.setStatus(JobStatus.PENDING);
        job.setAttempts(0);
        job.setMaxRetries(request.maxRetries() == null ? 3 : request.maxRetries());

        if (type == ScheduleType.CRON) {
            if (request.cronExpression() == null || request.cronExpression().isBlank()) {
                throw new IllegalArgumentException("cronExpression is required for CRON jobs");
            }
            ZonedDateTime nextZ = CronExpression.parse(request.cronExpression())
                    .next(ZonedDateTime.now(ZoneOffset.UTC));
            if (nextZ == null) {
                throw new IllegalArgumentException("cronExpression never fires");
            }
            job.setRunAt(nextZ.toInstant());
        } else if (type == ScheduleType.DELAYED) {
            if (request.runAt() == null) {
                throw new IllegalArgumentException("runAt is required for DELAYED jobs");
            }
            job.setRunAt(request.runAt());
        } else {
            job.setRunAt(Instant.now());
        }

        return JobResponse.from(jobRepository.save(job));
    }

    @Transactional(readOnly = true)
    public JobResponse get(UUID id) {
        return JobResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public List<ExecutionResponse> executions(UUID id) {
        find(id);
        return executionRepository.findByJobIdOrderByStartedAtDesc(id).stream()
                .map(ExecutionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<JobResponse> list(JobStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        if (status == null) {
            return jobRepository.findAll(pageable).map(JobResponse::from);
        }
        return jobRepository.findByStatus(status, pageable).map(JobResponse::from);
    }

    @Transactional
    public JobResponse cancel(UUID id) {
        Job job = find(id);
        if (job.getStatus() == JobStatus.PENDING || job.getStatus() == JobStatus.QUEUED) {
            job.setStatus(JobStatus.CANCELLED);
            jobRepository.save(job);
        }
        return JobResponse.from(job);
    }

    private Job find(UUID id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job not found: " + id));
    }
}
