package com.elevate.health_care.features.clinic.dto;

import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ClinicResponse(
        UUID id,
        String name,
        AddressDto address,
        String phone,
        List<String> facilities,
        List<String> photos,
        List<String> specialties,
        List<WorkingHoursDto> workingHours,
        BigDecimal ratingAvg,
        ApprovalStatus approvalStatus,
        String timezone,
        Instant createdAt,
        Instant updatedAt
) {}
