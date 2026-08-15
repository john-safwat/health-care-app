package com.elevate.health_care.features.reservation.dto;

import jakarta.validation.constraints.Size;

public record CancelReservationRequest(
        @Size(max = 500) String reason
) {}
