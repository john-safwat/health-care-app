package com.elevate.health_care.features.auth.dto;

import com.elevate.health_care.common.validation.SecurePassword;
import jakarta.validation.constraints.NotBlank;

public record ResetPasswordRequest(
        @NotBlank(message = "{validation.resetToken.required}")
        String resetToken,

        @SecurePassword
        String newPassword
) {
}

