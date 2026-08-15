package com.elevate.health_care.features.specialty.dto;

import java.util.UUID;

public record SpecialtyResponse(
        UUID id,
        String code,
        String name,
        String description,
        String iconUrl,
        boolean isActive
) {}
