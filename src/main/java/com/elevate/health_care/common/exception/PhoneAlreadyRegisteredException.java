package com.elevate.health_care.common.exception;

/**
 * Raised when a registration tries to reuse a phone number that already has an account — the
 * {@code users.phone} unique constraint fires, {@code AuthService} catches the
 * {@code DataIntegrityViolationException} and rethrows this. Mapped to {@code 409} with the
 * localized {@code auth.phoneAlreadyRegistered} message (CLAUDE.md §10). The message here is a
 * generic, PII-free string for server-side logging; the client-facing message comes from the
 * i18n bundle.
 */
public class PhoneAlreadyRegisteredException extends RuntimeException {

    public PhoneAlreadyRegisteredException() {
        super("An account with this phone number already exists");
    }
}