package com.elevate.health_care.features.doctor.dto;

import java.util.UUID;

/** Read shape of {@link com.elevate.health_care.features.doctor.entity.Credential}. */
public record CredentialResponse(
        UUID id,
        String title,
        String issuer,
        Integer year) {
}
