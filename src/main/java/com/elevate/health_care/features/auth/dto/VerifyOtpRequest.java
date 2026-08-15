package com.elevate.health_care.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyOtpRequest(
        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        String email,

        @NotBlank(message = "{validation.otp.required}")
        @Pattern(regexp = "^\\d{6}$", message = "{validation.otp.invalid}")
        String otp
) {
}
