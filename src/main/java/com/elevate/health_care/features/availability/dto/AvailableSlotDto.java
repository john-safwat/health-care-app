package com.elevate.health_care.features.availability.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AvailableSlotDto(
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        UUID doctorId,
        UUID clinicId
) {}
