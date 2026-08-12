package com.elevate.health_care.specialty.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload for creating/renaming a specialty ({@code POST}/{@code PUT
 * /v1/specialties}). The name is trimmed by the service and must be unique —
 * matching is case-sensitive (same semantics as the {@code UNIQUE} constraint on
 * {@code specialty.name}), with duplicates mapped to 409 by the service.
 */
public record SpecialtyRequest(
        @NotBlank @Size(max = 255) String name
) {}
