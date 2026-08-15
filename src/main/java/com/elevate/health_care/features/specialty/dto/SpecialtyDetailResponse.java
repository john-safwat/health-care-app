package com.elevate.health_care.features.specialty.dto;

import java.time.Instant;
import java.util.UUID;

public record SpecialtyDetailResponse(
        UUID id,
        String code,
        String nameEn,
        String nameAr,
        String descriptionEn,
        String descriptionAr,
        String iconUrl,
        boolean isActive,
        Instant createdAt,
        Instant updatedAt
) {}
