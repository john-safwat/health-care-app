package com.elevate.health_care.features.reservation.dto;

import com.elevate.health_care.features.reservation.entity.ReservationType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record CreateReservationRequest(
        @NotNull UUID doctorId,
        UUID clinicId,
        UUID dependentId,
        @NotNull ReservationType reservationType,
        @NotNull LocalDate appointmentDate,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @Size(max = 2000) String notes
) {}
