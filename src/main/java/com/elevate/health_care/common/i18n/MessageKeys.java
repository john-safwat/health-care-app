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
    public static final String ERROR_USER_NOT_FOUND = "error.userNotFound";
    public static final String ERROR_INVALID_PASSWORD = "error.invalidPassword";
    public static final String ERROR_ENTITY_NOT_FOUND = "error.entityNotFound";
    public static final String ERROR_SLOT_ALREADY_BOOKED = "error.slotAlreadyBooked";

    // Auth/registration DTO validation messages (features/auth/dto). Each is referenced
    // explicitly from a DTO field via message="{...}" so a field carries the right key
    // rather than the generic jakarta.validation.constraints.* override.
    public static final String VALIDATION_EMAIL_REQUIRED = "validation.email.required";
    public static final String VALIDATION_EMAIL_INVALID = "validation.email.invalid";
    public static final String VALIDATION_PASSWORD_REQUIRED = "validation.password.required";
    public static final String VALIDATION_PASSWORD_WEAK = "validation.password.weak";
    public static final String VALIDATION_PASSWORD_COMPROMISED = "validation.password.compromised";
    public static final String VALIDATION_PASSWORD_TOO_LONG = "validation.password.tooLong";
    public static final String VALIDATION_NAME_REQUIRED = "validation.name.required";
    public static final String VALIDATION_PHONE_INVALID = "validation.phone.invalid";
    public static final String VALIDATION_DEPARTMENT_REQUIRED = "validation.department.required";
    public static final String VALIDATION_PERMISSIONS_LEVEL_REQUIRED = "validation.permissionsLevel.required";
    public static final String VALIDATION_REFRESH_TOKEN_REQUIRED = "validation.refreshToken.required";
    public static final String VALIDATION_OTP_REQUIRED = "validation.otp.required";
    public static final String VALIDATION_OTP_INVALID = "validation.otp.invalid";
    public static final String VALIDATION_RESET_TOKEN_REQUIRED = "validation.resetToken.required";

    // Auth-domain error messages (features/auth/service/AuthServiceImpl + HealthCareExceptionHandler).
    public static final String AUTH_INVALID_CREDENTIALS = "auth.invalidCredentials";
    public static final String AUTH_EMAIL_ALREADY_REGISTERED = "auth.emailAlreadyRegistered";
    public static final String AUTH_PHONE_ALREADY_REGISTERED = "auth.phoneAlreadyRegistered";
    public static final String AUTH_INVALID_OTP = "auth.invalidOtp";
    public static final String AUTH_OTP_RATE_LIMIT_EXCEEDED = "auth.otpRateLimitExceeded";
    public static final String AUTH_INVALID_RESET_TOKEN = "auth.invalidResetToken";

    // Email content (features/notification/messaging/EmailMessageSender + templates).
    public static final String EMAIL_OTP_SUBJECT = "email.otp.subject";
    public static final String EMAIL_OTP_HEADING = "email.otp.heading";
    public static final String EMAIL_OTP_BODY = "email.otp.body";
    public static final String EMAIL_OTP_EXPIRY_NOTE = "email.otp.expiryNote";
    public static final String EMAIL_OTP_IGNORE_NOTE = "email.otp.ignoreNote";

    public static final String EMAIL_WELCOME_SUBJECT = "email.welcome.subject";
    public static final String EMAIL_WELCOME_HEADING = "email.welcome.heading";
    public static final String EMAIL_WELCOME_BODY = "email.welcome.body";

    public static final String EMAIL_LOGIN_ALERT_SUBJECT = "email.loginAlert.subject";
    public static final String EMAIL_LOGIN_ALERT_HEADING = "email.loginAlert.heading";
    public static final String EMAIL_LOGIN_ALERT_BODY = "email.loginAlert.body";

    public static final String EMAIL_PASSWORD_RESET_SUCCESS_SUBJECT = "email.passwordResetSuccess.subject";
    public static final String EMAIL_PASSWORD_RESET_SUCCESS_HEADING = "email.passwordResetSuccess.heading";
    public static final String EMAIL_PASSWORD_RESET_SUCCESS_BODY = "email.passwordResetSuccess.body";

    public static final String EMAIL_FOOTER_COPYRIGHT = "email.footer.copyright";

    private MessageKeys() {
        // not instantiable
    }
}
