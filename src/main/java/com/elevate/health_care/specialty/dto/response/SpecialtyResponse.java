package com.elevate.health_care.specialty.dto.response;

import java.util.UUID;

public record SpecialtyResponse(
        UUID id,
        String name
) {}
