package com.elevate.health_care.features.admin.dto;

import java.util.UUID;

/**
 * Self-service view of {@link com.elevate.health_care.features.admin.entity.AdminProfile}.
 * {@code name}/{@code email}/{@code phone} come from the linked {@code AppUser} — account-level
 * fields, not editable through this profile (no account-edit endpoint exists yet).
 */
public record AdminProfileResponse(
        UUID id,
        String name,
        String email,
        String phone,
        String department,
        String permissionsLevel) {
}
