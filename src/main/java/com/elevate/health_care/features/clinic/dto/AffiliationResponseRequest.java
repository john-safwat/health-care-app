package com.elevate.health_care.features.clinic.dto;

import jakarta.validation.constraints.NotNull;

public record AffiliationResponseRequest(
        @NotNull Boolean accept
) {}
