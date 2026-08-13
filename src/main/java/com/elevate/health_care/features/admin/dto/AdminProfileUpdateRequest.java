package com.elevate.health_care.features.admin.dto;

import jakarta.validation.constraints.Size;

/**
 * Self-service partial update of {@link com.elevate.health_care.features.admin.entity.AdminProfile}.
 * {@code permissionsLevel} is deliberately excluded — a self-service permission-level edit would
 * let an admin escalate their own privileges. Changing it is left for a future
 * admin-provisioning endpoint (CLAUDE.md §11 security review).
 */
public record AdminProfileUpdateRequest(
        @Size(max = 100)
        String department) {
}
