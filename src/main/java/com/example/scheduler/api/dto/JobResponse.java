package com.example.scheduler.api.dto;

import com.example.scheduler.domain.Job;
import com.example.scheduler.domain.JobStatus;
import com.example.scheduler.domain.ScheduleType;

import java.time.Instant;
import java.util.UUID;

public record JobResponse(
        UUID id,
        String name,
        String payload,
        ScheduleType scheduleType,
        String cronExpression,
        Instant runAt,
        JobStatus status,
        int attempts,
        int maxRetries,
        String lastError,
        Instant createdAt,
        Instant updatedAt
) {
    public static JobResponse from(Job job) {
        return new JobResponse(
                job.getId(),
                job.getName(),
                job.getPayload(),
                job.getScheduleType(),
                job.getCronExpression(),
                job.getRunAt(),
                job.getStatus(),
                job.getAttempts(),
                job.getMaxRetries(),
                job.getLastError(),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }
}
