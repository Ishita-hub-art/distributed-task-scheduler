package com.example.scheduler.worker;

import com.example.scheduler.domain.Job;
import com.example.scheduler.domain.JobExecution;
import com.example.scheduler.domain.JobStatus;
import com.example.scheduler.domain.ScheduleType;
import com.example.scheduler.repository.JobExecutionRepository;
import com.example.scheduler.repository.JobRepository;
import com.example.scheduler.worker.handler.JobHandlerRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.UUID;

@Service
public class WorkerExecutionService {

    private static final Logger log = LoggerFactory.getLogger(WorkerExecutionService.class);

    private final JobRepository jobRepository;
    private final JobExecutionRepository executionRepository;
    private final JobHandlerRegistry handlerRegistry;
    private final MeterRegistry meterRegistry;

    public WorkerExecutionService(JobRepository jobRepository,
                                  JobExecutionRepository executionRepository,
                                  JobHandlerRegistry handlerRegistry,
                                  MeterRegistry meterRegistry) {
        this.jobRepository = jobRepository;
        this.executionRepository = executionRepository;
        this.handlerRegistry = handlerRegistry;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public void execute(UUID jobId, String workerId) {
        Job job = jobRepository.findById(jobId).orElse(null);
        if (job == null || job.getStatus() != JobStatus.QUEUED) {
            return;
        }

        job.setStatus(JobStatus.RUNNING);
        job.setAttempts(job.getAttempts() + 1);
        jobRepository.save(job);

        JobExecution execution = new JobExecution();
        execution.setJobId(job.getId());
        execution.setWorkerId(workerId);
        execution.setStartedAt(Instant.now());
        execution.setStatus("RUNNING");

        Timer.Sample sample = Timer.start(meterRegistry);

        try {
            handlerRegistry.execute(job);

            execution.setStatus("SUCCESS");
            execution.setFinishedAt(Instant.now());
            executionRepository.save(execution);

            if (job.getScheduleType() == ScheduleType.CRON) {
                ZonedDateTime nextZ = CronExpression.parse(job.getCronExpression())
                        .next(ZonedDateTime.now(ZoneOffset.UTC));
                Instant next = nextZ == null ? null : nextZ.toInstant();
                job.setRunAt(next == null ? Instant.now().plusSeconds(3600) : next);
                job.setStatus(JobStatus.PENDING);
                job.setAttempts(0);
            } else {
                job.setStatus(JobStatus.COMPLETED);
            }
            job.setLastError(null);
            jobRepository.save(job);

            sample.stop(meterRegistry.timer("scheduler.job.duration", "status", "success"));
            meterRegistry.counter("scheduler.jobs.completed").increment();
            log.info("Job {} completed by {}", job.getId(), workerId);

        } catch (Exception ex) {
            execution.setStatus("FAILED");
            execution.setFinishedAt(Instant.now());
            execution.setErrorMessage(ex.getMessage());
            executionRepository.save(execution);

            job.setLastError(ex.getMessage());
            if (job.getAttempts() <= job.getMaxRetries()) {
                long backoffSeconds = 5L * job.getAttempts();
                job.setRunAt(Instant.now().plusSeconds(backoffSeconds));
                job.setStatus(JobStatus.PENDING);
                log.warn("Job {} failed, retrying in {}s", job.getId(), backoffSeconds);
            } else {
                job.setStatus(JobStatus.FAILED);
                log.error("Job {} exhausted retries", job.getId());
            }
            jobRepository.save(job);

            sample.stop(meterRegistry.timer("scheduler.job.duration", "status", "failed"));
            meterRegistry.counter("scheduler.jobs.failed").increment();
        }
    }
}
