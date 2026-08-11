package com.elevate.health_care.doctor.dto.response;

import com.elevate.health_care.common.enums.Gender;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

public record AvailabilitySlotResponse(
        UUID id,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime
) {}
