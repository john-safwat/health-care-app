package com.elevate.health_care.features.review.dto;

import java.time.Instant;
import java.util.UUID;

public record ReviewResponse(
        UUID id,
        UUID reservationId,
        UUID patientId,
        String patientName,
        UUID doctorId,
        String doctorName,
        UUID clinicId,
        String clinicName,
        int rating,
        String comment,
        boolean isAnonymous,
        Instant createdAt
) {}
