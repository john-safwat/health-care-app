package com.elevate.health_care.features.auth.dto;

import com.elevate.health_care.common.validation.SecurePassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Platform-admin provisioning payload.
 *
 * <p><b>Not self-service:</b> gated behind {@code @PreAuthorize("hasRole('ADMIN')")} in
 * {@code AuthController} — only an existing platform Admin can provision another Admin.
 */
public record RegisterAdminRequest(
        @NotBlank(message = "{validation.name.required}")
        @Size(max = 100)
        String name,

        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        @Size(max = 255)
        String email,

        @NotBlank(message = "{validation.phone.invalid}")
        @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "{validation.phone.invalid}")
        String phone,

        @SecurePassword
        String password,

        @NotBlank(message = "{validation.department.required}")
        @Size(max = 100)
        String department,

        @NotBlank(message = "{validation.permissionsLevel.required}")
        @Size(max = 100)
        String permissionsLevel) {
}