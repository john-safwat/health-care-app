package com.elevate.health_care.common.exception;

/**
 * Raised when an operation would create a resource that already exists (e.g. a
 * signup email or phone that is already in use). Mapped to HTTP 409 CONFLICT by
 * {@code HealthCareExceptionHandler} per {@code CLAUDE.md} §10.
 *
 * <p>Carries the message-bundle key so the global handler can localize the
 * client-facing message from the request's {@code Locale} without the service
 * depending on {@code Locale} resolution itself.
 */
public class DuplicateResourceException extends RuntimeException {

    private final String messageKey;

    public DuplicateResourceException(String messageKey, String defaultMessage) {
        super(defaultMessage);
        this.messageKey = messageKey;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
