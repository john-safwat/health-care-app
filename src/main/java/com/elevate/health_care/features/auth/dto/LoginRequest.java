package com.elevate.health_care.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Inbound login payload. Only presence and email format are validated — {@code password} is
 * deliberately <em>not</em> annotated {@link SecurePassword @SecurePassword}, because a stored
 * password may predate the policy and must still authenticate (CLAUDE.md §9). The actual
 * credential check happens in {@code AuthService.login} / the authentication provider.
 *
 * <p>Every field message is an explicit {@code {key}} so the right localized text is used per
 * {@code Accept-Language} rather than the generic Bean Validation override.
 */
public record LoginRequest(
        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        String email,

        @NotBlank(message = "{validation.password.required}")
        String password) {
}