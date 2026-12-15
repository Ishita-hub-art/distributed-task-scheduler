package com.example.scheduler.service;

import com.example.scheduler.api.dto.CreateJobRequest;
import com.example.scheduler.api.dto.JobResponse;
import com.example.scheduler.domain.Job;
import com.example.scheduler.domain.JobStatus;
import com.example.scheduler.domain.ScheduleType;
import com.example.scheduler.repository.JobExecutionRepository;
import com.example.scheduler.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock JobRepository jobRepository;
    @Mock JobExecutionRepository executionRepository;
    @InjectMocks JobService jobService;

    @Test
    void createsImmediateJobAsPending() {
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> {
            Job j = inv.getArgument(0);
            j.setId(UUID.randomUUID());
            return j;
        });

        JobResponse response = jobService.create(
                new CreateJobRequest("email", "welcome", ScheduleType.IMMEDIATE, null, null, 3));

        assertEquals(JobStatus.PENDING, response.status());
        assertEquals(ScheduleType.IMMEDIATE, response.scheduleType());
        assertNotNull(response.runAt());
        assertEquals(3, response.maxRetries());
    }

    @Test
    void cronJobGetsFutureRunTime() {
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> {
            Job j = inv.getArgument(0);
            j.setId(UUID.randomUUID());
            return j;
        });

        JobResponse response = jobService.create(
                new CreateJobRequest("report", "{}", ScheduleType.CRON, "0 * * * * *", null, 2));

        assertEquals(JobStatus.PENDING, response.status());
        assertTrue(response.runAt().isAfter(Instant.now()));
    }

    @Test
    void cronJobRequiresExpression() {
        assertThrows(IllegalArgumentException.class, () -> jobService.create(
                new CreateJobRequest("report", "{}", ScheduleType.CRON, null, null, 2)));
    }
}
