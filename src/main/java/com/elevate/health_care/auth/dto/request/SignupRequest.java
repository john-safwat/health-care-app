package com.elevate.health_care.auth.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Inbound payload for {@code POST /v1/auth/signup}. Deliberately has no {@code role}
 * field: self-signup always creates a {@code PATIENT} account — any other role
 * (DOCTOR, CLINIC_ADMIN, ADMIN) is provisioned by an admin-managed flow, not
 * self-assigned, to prevent privilege escalation.
 */
public record SignupRequest(
        @NotBlank String name,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        String phone
) {}
