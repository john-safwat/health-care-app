package com.elevate.health_care.features.patient.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Past;
import java.time.LocalDate;
import java.util.List;

/**
 * Self-service partial update of {@link com.elevate.health_care.features.patient.entity.PatientProfile}.
 * Dependents are managed through the dedicated {@code /me/dependents} sub-resource, not here.
 */
public record PatientProfileUpdateRequest(
        @Past
        LocalDate dob,

        List<String> allergies,

        @Valid
        InsuranceRequest insurance) {
}
