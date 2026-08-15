package com.elevate.health_care.features.availability.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record CreateScheduleOverrideRequest(
        UUID clinicId,
        @NotNull LocalDate overrideDate,
        boolean isUnavailable,
        LocalTime customStartTime,
        LocalTime customEndTime,
        @Size(max = 255) String reason
) {}
