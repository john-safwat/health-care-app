package com.elevate.health_care.features.patient.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Self-service view of {@link com.elevate.health_care.features.patient.entity.PatientProfile}.
 * {@code name}/{@code email}/{@code phone} come from the linked {@code AppUser} — account-level
 * fields, not editable through this profile (no account-edit endpoint exists yet).
 */
public record PatientProfileResponse(
        UUID id,
        String name,
        String email,
        String phone,
        LocalDate dob,
        List<String> allergies,
        InsuranceResponse insurance,
        List<DependentResponse> dependents) {
}
