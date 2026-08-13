package com.elevate.health_care.features.auth.dto;

import com.elevate.health_care.common.validation.SecurePassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/**
 * Self-service patient registration payload. {@code password} is checked against the full
 * policy via {@link SecurePassword @SecurePassword}; {@code allergies} is optional and may be
 * empty/null. The {@code @Size(max = 50)} on the list and {@code @Size(max = 100)} per element
 * are anti-abuse bounds (an unbounded client-submitted list), not a business rule.
 */
public record RegisterPatientRequest(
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

        @Past
        LocalDate dob,

        @Size(max = 50)
        List<@NotBlank @Size(max = 100) String> allergies) {
}