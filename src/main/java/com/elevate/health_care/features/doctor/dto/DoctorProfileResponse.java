package com.elevate.health_care.features.doctor.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Self-service view of {@link com.elevate.health_care.features.doctor.entity.DoctorProfile}.
 * {@code name}/{@code email}/{@code phone} come from the linked {@code AppUser} — account-level
 * fields, not editable through this profile (no account-edit endpoint exists yet).
 */
public record DoctorProfileResponse(
        UUID id,
        String name,
        String email,
        String phone,
        String bio,
        List<String> specialties,
        BigDecimal pricePerVisit,
        List<CredentialResponse> credentials) {
}
