package com.elevate.health_care.features.auth.dto;

import com.elevate.health_care.features.auth.enitity.UserRoles;
import java.util.Set;

/**
 * Shared response for {@code AuthService.login} and all four {@code register*} methods — same
 * shape (the task's {@code LoginResponse} is unified into this to avoid duplicating the fields
 * under two names). {@code roles} is the user's full set; login returns whatever the account
 * carries, a register method returns the single role it just provisioned.
 *
 * // TODO: a {@code token} (JWT access) field will be added here once the token-issuing step is
 * // wired into the login flow (out of scope for this pass — no JWT/token in this layer yet).
 */
public record AuthResponse(
        java.util.UUID userId,
        String email,
        String name,
        Set<UserRoles> roles) {
}