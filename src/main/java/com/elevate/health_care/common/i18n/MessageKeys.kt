package com.elevate.health_care.common.i18n

/**
 * Message-bundle keys for system (error/validation/envelope) messages, kept as
 * constants so a typo in code fails a compile/test rather than silently falling
 * back to the default message at runtime. Keys must exist in every bundle under
 * `src/main/resources/i18n/` (see docs/05-localization.md).
 */
object MessageKeys {
    const val ERROR_UNEXPECTED = "error.unexpected"
    const val ERROR_UNAUTHORIZED = "error.unauthorized"
    const val ERROR_FORBIDDEN = "error.forbidden"
    const val ERROR_VALIDATION = "error.validation"
}
