package com.elevate.health_care.features.auth.dto;

public record VerifyOtpResponse(
        String resetToken,
        long expiresInSeconds
) {
}
