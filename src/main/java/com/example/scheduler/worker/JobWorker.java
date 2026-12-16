package com.example.scheduler.worker;

import com.example.scheduler.scheduler.JobDispatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnExpression("'${app.role:api}' == 'worker' or '${app.role:api}' == 'all'")
public class JobWorker {

    private static final Logger log = LoggerFactory.getLogger(JobWorker.class);
    private static final String LEASE_PREFIX = "scheduler:lease:";

    private final WorkerExecutionService executionService;
    private final StringRedisTemplate redis;
    private final String workerId;

    public JobWorker(WorkerExecutionService executionService,
                     StringRedisTemplate redis,
                     @Value("${app.worker.id:worker-1}") String workerId) {
        this.executionService = executionService;
        this.redis = redis;
        this.workerId = workerId;
    }

    @Scheduled(fixedDelay = 500)
    public void pollAndExecute() {
        String jobId = redis.opsForList().leftPop(JobDispatcher.READY_QUEUE, 2, TimeUnit.SECONDS);
        if (jobId == null) {
            return;
        }

        String leaseKey = LEASE_PREFIX + jobId;
        Boolean acquired = redis.opsForValue().setIfAbsent(leaseKey, workerId, Duration.ofSeconds(60));
        if (!Boolean.TRUE.equals(acquired)) {
            log.warn("Lease already held for job {}, skipping", jobId);
            return;
        }

        try {
            executionService.execute(UUID.fromString(jobId), workerId);
        } catch (Exception ex) {
            log.error("Worker {} failed processing job {}", workerId, jobId, ex);
        } finally {
            redis.delete(leaseKey);
        }
    }
}
