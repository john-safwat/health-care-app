package com.elevate.health_care.features.auth.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Payload for {@code POST /api/v1/auth/refresh} and {@code POST /api/v1/auth/logout} — both
 * operate on a refresh token presented in the body rather than a {@code Bearer} access token, so
 * they work even after the access token has already expired.
 */
public record RefreshTokenRequest(
        @NotBlank(message = "{validation.refreshToken.required}")
        String refreshToken) {
}
