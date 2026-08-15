package com.elevate.health_care.features.reservation.dto;

import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateReservationStatusRequest(
        @NotNull ReservationStatus status,
        @Size(max = 500) String reason
) {}
