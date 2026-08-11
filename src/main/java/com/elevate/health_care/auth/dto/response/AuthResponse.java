package com.elevate.health_care.auth.dto.response;

/**
 * Token pair returned by signup/login/refresh. {@code expiresIn} is the access
 * token lifetime in milliseconds; the refresh token has its own (longer) lifetime
 * configured via {@code jwt.refresh.token.expiry.time}.
 */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        AuthUserResponse user
) {}
