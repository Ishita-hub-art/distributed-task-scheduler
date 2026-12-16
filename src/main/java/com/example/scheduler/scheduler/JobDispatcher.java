package com.example.scheduler.scheduler;

import com.example.scheduler.domain.Job;
import com.example.scheduler.domain.JobStatus;
import com.example.scheduler.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
@ConditionalOnExpression("'${app.role:api}' == 'api' or '${app.role:api}' == 'all'")
public class JobDispatcher {

    public static final String READY_QUEUE = "scheduler:ready";
    private static final Logger log = LoggerFactory.getLogger(JobDispatcher.class);

    private final JobRepository jobRepository;
    private final StringRedisTemplate redis;

    public JobDispatcher(JobRepository jobRepository, StringRedisTemplate redis) {
        this.jobRepository = jobRepository;
        this.redis = redis;
    }

    @Scheduled(fixedDelayString = "${app.dispatcher.interval-ms:1000}")
    @Transactional
    public void dispatchDueJobs() {
        List<Job> due = jobRepository.findTop50ByStatusAndRunAtLessThanEqualOrderByRunAtAsc(
                JobStatus.PENDING, Instant.now());

        for (Job job : due) {
            job.setStatus(JobStatus.QUEUED);
            jobRepository.save(job);
            redis.opsForList().rightPush(READY_QUEUE, job.getId().toString());
            log.info("Queued job {} ({})", job.getId(), job.getName());
        }
    }

    @Scheduled(fixedDelayString = "${app.dispatcher.recovery-interval-ms:15000}")
    @Transactional
    public void recoverStaleJobs() {
        Instant cutoff = Instant.now().minusSeconds(90);
        List<Job> stale = jobRepository.findTop50ByStatusAndUpdatedAtBeforeOrderByUpdatedAtAsc(
                JobStatus.RUNNING, cutoff);

        for (Job job : stale) {
            if (job.getAttempts() <= job.getMaxRetries()) {
                job.setStatus(JobStatus.PENDING);
                job.setRunAt(Instant.now());
                job.setLastError("Recovered after worker heartbeat timeout");
                log.warn("Recovered stale running job {}, requeueing", job.getId());
            } else {
                job.setStatus(JobStatus.FAILED);
                job.setLastError("Worker crashed and retries exhausted");
                log.error("Stale job {} exhausted retries", job.getId());
            }
            jobRepository.save(job);
        }
    }
}
