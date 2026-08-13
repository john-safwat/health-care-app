package com.elevate.health_care.features.auth.dto;

import com.elevate.health_care.common.validation.SecurePassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Platform-admin provisioning payload.
 *
 * <p><b>Not self-service:</b> once controllers exist, this is gated behind
 * {@code @PreAuthorize("hasRole('ADMIN')")} so only an existing platform Admin can provision
 * another Admin. The service method is built now regardless — the authorization gate is a
 * controller-layer concern for later.
 */
public record RegisterAdminRequest(
        @NotBlank(message = "{validation.name.required}")
        String name,

        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        String email,

        @NotBlank(message = "{validation.phone.invalid}")
        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "{validation.phone.invalid}")
        String phone,

        @SecurePassword
        String password,

        @NotBlank
        String department,

        @NotBlank
        String permissionsLevel) {
}