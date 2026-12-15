package com.example.scheduler.api.dto;

import com.example.scheduler.domain.JobExecution;

import java.time.Instant;
import java.util.UUID;

public record ExecutionResponse(
        UUID id,
        String workerId,
        Instant startedAt,
        Instant finishedAt,
        String status,
        String errorMessage
) {
    public static ExecutionResponse from(JobExecution execution) {
        return new ExecutionResponse(
                execution.getId(),
                execution.getWorkerId(),
                execution.getStartedAt(),
                execution.getFinishedAt(),
                execution.getStatus(),
                execution.getErrorMessage()
        );
    }
}
