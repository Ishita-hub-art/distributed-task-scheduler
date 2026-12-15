package com.example.scheduler.api.dto;

import com.example.scheduler.domain.ScheduleType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;

public record CreateJobRequest(
        @NotBlank String name,
        String payload,
        ScheduleType scheduleType,
        String cronExpression,
        Instant runAt,
        @Min(0) Integer maxRetries
) {}
