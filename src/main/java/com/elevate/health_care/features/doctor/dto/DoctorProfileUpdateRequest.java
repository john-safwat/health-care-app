package com.elevate.health_care.features.doctor.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * Self-service partial update of {@link com.elevate.health_care.features.doctor.entity.DoctorProfile}.
 * Credentials are managed through the dedicated {@code /me/credentials} sub-resource, not here.
 */
public record DoctorProfileUpdateRequest(
        @Size(max = 2000)
        String bio,

        @Size(max = 20)
        List<@NotBlank @Size(max = 100) String> specialties,

        @Positive
        @Digits(integer = 8, fraction = 2)
        BigDecimal pricePerVisit) {
}
