package com.elevate.health_care.features.auth.dto;

import com.elevate.health_care.common.validation.SecurePassword;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * Doctor registration payload. {@code pricePerVisit} must be present and positive; each element
 * of {@code credentials} is validated via {@link Valid @Valid} on the list (Bean Validation
 * cascades into {@link CredentialInput}). List-length caps ({@code specialties}/{@code credentials})
 * and per-element {@code @Size} bounds are anti-abuse limits against an unbounded client payload,
 * not a business rule.
 */
public record RegisterDoctorRequest(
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

        @Size(max = 2000)
        String bio,

        @Size(max = 20)
        List<@NotBlank @Size(max = 100) String> specialties,

        @NotNull
        @Positive
        @Digits(integer = 8, fraction = 2)
        BigDecimal pricePerVisit,

        @Valid
        @NotEmpty
        @Size(max = 20)
        List<CredentialInput> credentials) {

    /**
     * One professional credential attached at registration. {@code title} is required;
     * {@code issuer} and {@code year} are optional context.
     */
    public record CredentialInput(
            @NotBlank
            @Size(max = 200)
            String title,

            @Size(max = 200)
            String issuer,

            @Min(1900)
            Integer year) {
    }
}
