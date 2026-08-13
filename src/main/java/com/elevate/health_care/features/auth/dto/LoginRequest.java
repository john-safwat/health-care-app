package com.elevate.health_care.features.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Inbound login payload. Only presence, email format, and a length cap are validated —
 * {@code password} is deliberately <em>not</em> annotated {@link SecurePassword @SecurePassword},
 * because a stored password may predate the complexity policy and must still authenticate
 * (CLAUDE.md §9). The actual credential check happens in {@code AuthServiceImpl.login} / the
 * authentication provider.
 *
 * <p>The {@code @Size(max = 72)} cap doesn't conflict with that: every password that was ever
 * successfully stored was hashed by {@code BCryptPasswordEncoder.encode()} at registration time,
 * which already rejects (throws) anything over 72 bytes — so no legitimately-storable password
 * is excluded, and this just turns an oversized login attempt into a clean 400 instead of an
 * unhandled {@code IllegalArgumentException} (500) from {@code PasswordEncoder.matches(...)}.
 *
 * <p>Every field message is an explicit {@code {key}} so the right localized text is used per
 * {@code Accept-Language} rather than the generic Bean Validation override.
 */
public record LoginRequest(
        @NotBlank(message = "{validation.email.required}")
        @Email(message = "{validation.email.invalid}")
        @Size(max = 255)
        String email,

        @NotBlank(message = "{validation.password.required}")
        @Size(max = 72, message = "{validation.password.tooLong}")
        String password) {
}