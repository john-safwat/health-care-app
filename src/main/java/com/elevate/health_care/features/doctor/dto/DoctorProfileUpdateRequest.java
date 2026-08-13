package com.elevate.health_care.features.doctor.dto;

import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

/**
 * Self-service partial update of {@link com.elevate.health_care.features.doctor.entity.DoctorProfile}.
 * Credentials are managed through the dedicated {@code /me/credentials} sub-resource, not here.
 */
public record DoctorProfileUpdateRequest(
        String bio,

        List<String> specialties,

        @Positive
        BigDecimal pricePerVisit) {
}
