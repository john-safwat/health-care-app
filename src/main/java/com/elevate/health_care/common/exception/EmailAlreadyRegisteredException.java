package com.elevate.health_care.common.exception;

/**
 * Raised when a registration tries to reuse an email that already has an account — the
 * {@code users.email} unique constraint fires, {@code AuthService} catches the
 * {@code DataIntegrityViolationException} and rethrows this. Mapped to {@code 409} with the
 * localized {@code auth.emailAlreadyRegistered} message (CLAUDE.md §10). The message here is a
 * generic, PII-free string for server-side logging; the client-facing message comes from the
 * i18n bundle.
 */
public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException() {
        super("An account with this email already exists");
    }
}