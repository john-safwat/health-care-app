package com.elevate.health_care.doctor.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * One weekly recurring slot in the full-replace availability payload
 * ({@code PUT /v1/doctors/me/availability}). {@code startTime} must be before
 * {@code endTime} (cross-field rule validated via {@link AssertTrue} so it
 * surfaces as a {@code 400} with the localized message).
 */
public record AvailabilitySlotRequest(
        @NotNull DayOfWeek dayOfWeek,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime
) {
    @AssertTrue(message = "{doctor.availability.invalidRange}")
    public boolean isValidRange() {
        return endTime == null || startTime == null || endTime.isAfter(startTime);
    }
}
