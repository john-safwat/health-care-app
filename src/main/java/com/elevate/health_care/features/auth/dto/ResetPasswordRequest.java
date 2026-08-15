package com.elevate.health_care.features.auth.dto;

import com.elevate.health_care.common.validation.SecurePassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ResetPasswordRequest(
        @NotBlank(message = "{validation.email.not_blank}")
        @Email(message = "{validation.email.invalid}")
        String email,

        @NotBlank(message = "{validation.otp.not_blank}")
        @Pattern(regexp = "^\\d{6}$", message = "{validation.otp.invalid}")
        String otp,

        @SecurePassword
        String newPassword
) {
}
