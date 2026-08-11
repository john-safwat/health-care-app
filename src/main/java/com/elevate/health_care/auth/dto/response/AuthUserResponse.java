package com.elevate.health_care.auth.dto.response;

import com.elevate.health_care.auth.enums.UserRoles;
import java.util.Set;
import java.util.UUID;

/**
 * Authenticated user identity returned inside {@link AuthResponse}. {@code phone}
 * is optional (signup does not require it).
 */
public record AuthUserResponse(
        UUID id,
        String name,
        String email,
        String phone,
        Set<UserRoles> roles
) {}
