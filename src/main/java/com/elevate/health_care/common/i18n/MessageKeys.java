package com.elevate.health_care.common.i18n;

/**
 * Message-bundle keys for system (error/validation/envelope) messages, kept as
 * constants so a typo in code fails a compile/test rather than silently falling
 * back to the default message at runtime. Keys must exist in every bundle under
 * {@code src/main/resources/i18n/} (see {@code docs/05-localization.md}).
 */
public final class MessageKeys {

    public static final String ERROR_UNEXPECTED = "error.unexpected";
    public static final String ERROR_UNAUTHORIZED = "error.unauthorized";
    public static final String ERROR_FORBIDDEN = "error.forbidden";
    public static final String ERROR_VALIDATION = "error.validation";
    public static final String HOME_HELLO = "home.hello";

    private MessageKeys() {
        // not instantiable
    }
}
