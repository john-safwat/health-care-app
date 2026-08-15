package com.elevate.health_care.features.admin.dto;

import java.time.Instant;
import java.util.UUID;

public record UserSummaryResponse(
        UUID id,
        String name,
        String email,
        String phone,
        String role,
        Instant createdAt
) {}
