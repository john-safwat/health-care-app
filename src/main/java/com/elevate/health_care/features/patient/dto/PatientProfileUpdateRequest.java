package com.elevate.health_care.features.patient.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * Self-service partial update of {@link com.elevate.health_care.features.patient.entity.PatientProfile}.
 * Dependents are managed through the dedicated {@code /me/dependents} sub-resource, not here.
 */
public record PatientProfileUpdateRequest(
        @Past
        LocalDate dob,

        @Size(max = 50)
        List<@NotBlank @Size(max = 100) String> allergies,

        @Valid
        InsuranceRequest insurance) {
}
