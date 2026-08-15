package com.elevate.health_care.features.availability.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record ScheduleOverrideResponse(
        UUID id,
        UUID doctorId,
        UUID clinicId,
        LocalDate overrideDate,
        boolean isUnavailable,
        LocalTime customStartTime,
        LocalTime customEndTime,
        String reason,
        Instant createdAt
) {}
