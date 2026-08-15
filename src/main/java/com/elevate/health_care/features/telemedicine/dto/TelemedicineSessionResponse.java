package com.elevate.health_care.features.telemedicine.dto;

import com.elevate.health_care.features.telemedicine.entity.SessionStatus;
import java.time.Instant;
import java.util.UUID;

public record TelemedicineSessionResponse(
        UUID id,
        UUID reservationId,
        UUID doctorId,
        String doctorName,
        UUID patientId,
        String patientName,
        String roomId,
        SessionStatus sessionStatus,
        Instant startedAt,
        Instant endedAt,
        Instant createdAt
) {}
