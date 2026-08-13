package com.elevate.health_care.features.doctor.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Create payload for a doctor's {@link com.elevate.health_care.features.doctor.entity.Credential}. */
public record CredentialRequest(
        @NotBlank
        @Size(max = 200)
        String title,

        @Size(max = 200)
        String issuer,

        @Min(1900)
        Integer year) {
}
