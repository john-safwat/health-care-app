package com.elevate.health_care.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordRequest(
        @NotBlank(message = "{validation.email.not_blank}")
        @Email(message = "{validation.email.invalid}")
        String email
) {
}
