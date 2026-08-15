package com.elevate.health_care.features.clinic.dto;

import com.elevate.health_care.features.clinic.entity.AffiliationStatus;
import java.time.Instant;
import java.util.UUID;

public record DoctorAffiliationResponse(
        UUID affiliationId,
        UUID doctorId,
        String doctorName,
        String doctorEmail,
        UUID clinicId,
        String clinicName,
        AffiliationStatus status,
        Instant invitedAt,
        Instant respondedAt
) {}
