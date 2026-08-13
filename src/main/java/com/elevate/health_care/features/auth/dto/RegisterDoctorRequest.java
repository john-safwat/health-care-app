package com.elevate.health_care.features.auth.dto;

import com.elevate.health_care.common.validation.SecurePassword;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;

/**
 * Doctor registration payload. {@code pricePerVisit} must be present and positive; each element
 * of {@code credentials} is validated via {@link Valid @Valid} on the list (Bean Validation
 * cascades into {@link CredentialInput}).
 */
public record RegisterDoctorRequest(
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

        String bio,

        List<String> specialties,

        @NotNull
        @Positive
        BigDecimal pricePerVisit,

        @Valid
        @NotEmpty
        List<CredentialInput> credentials) {

    /**
     * One professional credential attached at registration. {@code title} is required;
     * {@code issuer} and {@code year} are optional context.
     */
    public record CredentialInput(
            @NotBlank
            String title,

            String issuer,

            Integer year) {
    }
}