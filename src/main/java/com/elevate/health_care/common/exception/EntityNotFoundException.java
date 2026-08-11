package com.elevate.health_care.common.exception;

/**
 * Raised when a requested resource does not exist (e.g. the authenticated
 * user has no patient profile yet). Mapped to HTTP 404 NOT FOUND by
 * {@code HealthCareExceptionHandler} per {@code CLAUDE.md} §10.
 *
 * <p>Carries the message-bundle key so the global handler can localize the
 * client-facing message from the request's {@code Locale} without the service
 * depending on {@code Locale} resolution itself.
 */
public class EntityNotFoundException extends RuntimeException {

    private final String messageKey;

    public EntityNotFoundException(String messageKey, String defaultMessage) {
        super(defaultMessage);
        this.messageKey = messageKey;
    }

    public String getMessageKey() {
        return messageKey;
    }
}
