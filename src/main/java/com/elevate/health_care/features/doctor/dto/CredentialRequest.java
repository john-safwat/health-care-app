package com.elevate.health_care.features.doctor.dto;

import jakarta.validation.constraints.NotBlank;

/** Create payload for a doctor's {@link com.elevate.health_care.features.doctor.entity.Credential}. */
public record CredentialRequest(
        @NotBlank
        String title,

        String issuer,

        Integer year) {
}
