package com.elevate.health_care.features.auth.dto;

import com.elevate.health_care.features.auth.enitity.UserRoles;
import java.util.Set;

/**
 * Shared response for {@code AuthServiceImpl.login}, {@code refreshToken}, and all four
 * {@code register*} methods — same shape (the task's {@code LoginResponse} is unified into this
 * to avoid duplicating the fields under two names). {@code roles} is the user's full set; login
 * returns whatever the account carries, a register method returns the single role it just
 * provisioned.
 *
 * <p>{@code accessToken} is a short-lived JWT (see {@code JWTService.generateToken}) sent as a
 * {@code Bearer} token on every subsequent request. {@code refreshToken} is a longer-lived JWT
 * used only against {@code POST /api/v1/auth/refresh} to mint a new {@code accessToken} without
 * re-authenticating; it is tracked server-side (see {@code RefreshToken} entity) so it can be
 * revoked before its natural expiry.
 */
public record AuthResponse(
        java.util.UUID userId,
        String email,
        String name,
        Set<UserRoles> roles,
        String accessToken,
        String refreshToken) {
}