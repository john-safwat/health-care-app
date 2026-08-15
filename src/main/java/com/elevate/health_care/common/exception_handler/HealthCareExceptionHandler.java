package com.elevate.health_care.common.exception_handler;

import com.elevate.health_care.common.exception.EmailAlreadyRegisteredException;
import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.common.exception.InvalidCredentialsException;
import com.elevate.health_care.common.exception.PhoneAlreadyRegisteredException;
import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.common.respose.FieldError;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

/**
 * Global error handler that maps thrown exceptions to a {@link BaseResponseBody.Fail}
 * envelope. Every handler logs the request path (server-side only, never in the
 * response body) and returns a generic client-facing message; raw exception
 * messages and stack traces never reach the client (see {@code CLAUDE.md} §10 / §11).
 *
 * <p>Client-facing messages are resolved from {@code messageSource} using the request's
 * {@code Accept-Language}-derived {@link Locale} (see
 * {@code com.elevate.health_care.common.config.LocalizationConfig}), with the historical
 * English string passed as the default so a missing/malformed message key degrades to
 * that text instead of failing the response.
 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class HealthCareExceptionHandler {

    private final MessageSource messageSource;

    /**
     * {@link MessageSource#getMessage(String, Object[], String, Locale)} returns {@code defaultMessage}
     * (never null) when the key is missing, so no null-check is needed.
     */
    private String messageFor(String key, String defaultMessage, Locale locale) {
        return messageSource.getMessage(key, null, defaultMessage, locale);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<BaseResponseBody<Object>> handleException(
            Exception exception, WebRequest webRequest, Locale locale) {
        log.error("Unhandled exception on {}", webRequest.getDescription(false), exception);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                messageFor(MessageKeys.ERROR_UNEXPECTED, "An unexpected error occurred.", locale),
                null));
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleAuthenticationException(
            Exception exception, WebRequest webRequest, Locale locale) {
        log.warn("Authentication failed on {}: {}", webRequest.getDescription(false), exception.getMessage());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.UNAUTHORIZED,
                messageFor(MessageKeys.ERROR_UNAUTHORIZED, "Authentication failed.", locale),
                null));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleAccessDeniedException(
            Exception exception, WebRequest webRequest, Locale locale) {
        log.warn("Access denied on {}: {}", webRequest.getDescription(false), exception.getMessage());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.FORBIDDEN,
                messageFor(
                        MessageKeys.ERROR_FORBIDDEN,
                        "Access denied: you don't have permission to access this resource.",
                        locale),
                null));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleInvalidCredentials(
            InvalidCredentialsException exception, WebRequest webRequest, Locale locale) {
        log.warn("Invalid credentials on {}", webRequest.getDescription(false));
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.UNAUTHORIZED,
                messageFor(MessageKeys.AUTH_INVALID_CREDENTIALS, "Invalid email or password.", locale),
                null));
    }

    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleEmailAlreadyRegistered(
            EmailAlreadyRegisteredException exception, WebRequest webRequest, Locale locale) {
        log.warn("Duplicate email registration on {}", webRequest.getDescription(false));
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.CONFLICT,
                messageFor(MessageKeys.AUTH_EMAIL_ALREADY_REGISTERED,
                        "An account with this email already exists.", locale),
                null));
    }

    @ExceptionHandler(PhoneAlreadyRegisteredException.class)
    public ResponseEntity<BaseResponseBody<Object>> handlePhoneAlreadyRegistered(
            PhoneAlreadyRegisteredException exception, WebRequest webRequest, Locale locale) {
        log.warn("Duplicate phone registration on {}", webRequest.getDescription(false));
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.CONFLICT,
                messageFor(MessageKeys.AUTH_PHONE_ALREADY_REGISTERED,
                        "An account with this phone number already exists.", locale),
                null));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleEntityNotFound(
            EntityNotFoundException exception, WebRequest webRequest, Locale locale) {
        log.warn("Entity not found on {}", webRequest.getDescription(false));
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
            HttpStatus.NOT_FOUND,
            messageFor(MessageKeys.ERROR_ENTITY_NOT_FOUND, "Resource not found.", locale),
            null));
    }

    @ExceptionHandler(com.elevate.health_care.common.exception.SlotAlreadyBookedException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleSlotAlreadyBooked(
            com.elevate.health_care.common.exception.SlotAlreadyBookedException exception, WebRequest webRequest, Locale locale) {
        log.warn("Slot already booked on {}: {}", webRequest.getDescription(false), exception.getMessage());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.CONFLICT,
                messageFor(MessageKeys.ERROR_SLOT_ALREADY_BOOKED, "The requested appointment slot is already booked.", locale),
                null));
    }

    @ExceptionHandler(com.elevate.health_care.common.exception.InvalidOtpException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleInvalidOtp(
            com.elevate.health_care.common.exception.InvalidOtpException exception, WebRequest webRequest, Locale locale) {
        log.warn("Invalid OTP attempt on {}", webRequest.getDescription(false));
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.BAD_REQUEST,
                messageFor(MessageKeys.AUTH_INVALID_OTP, "Invalid or expired OTP code.", locale),
                null));
    }

    @ExceptionHandler(com.elevate.health_care.common.exception.OtpRateLimitExceededException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleOtpRateLimitExceeded(
            com.elevate.health_care.common.exception.OtpRateLimitExceededException exception, WebRequest webRequest, Locale locale) {
        log.warn("OTP rate limit exceeded on {}", webRequest.getDescription(false));
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.TOO_MANY_REQUESTS,
                messageFor(MessageKeys.AUTH_OTP_RATE_LIMIT_EXCEEDED, "Too many failed attempts. Please request a new OTP.", locale),
                null));
    }

    @ExceptionHandler(com.elevate.health_care.common.exception.InvalidResetTokenException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleInvalidResetToken(
            com.elevate.health_care.common.exception.InvalidResetTokenException exception, WebRequest webRequest, Locale locale) {
        log.warn("Invalid reset token attempt on {}", webRequest.getDescription(false));
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.BAD_REQUEST,
                messageFor(MessageKeys.AUTH_INVALID_RESET_TOKEN, "Invalid or expired reset token. Please request a new one.", locale),
                null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleValidationException(
            MethodArgumentNotValidException exception, WebRequest webRequest, Locale locale) {
        // Each FieldError's defaultMessage is already localized by the validator's
        // MessageSourceMessageInterpolator (see ValidationConfig) for the request locale.
        List<FieldError> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(fe -> new FieldError(fe.getField(), fe.getDefaultMessage()))
                .collect(Collectors.toList());
        // Class-level / global constraints have no field — surface them with an empty field.
        exception.getBindingResult().getGlobalErrors().forEach(ge ->
                errors.add(new FieldError("", ge.getDefaultMessage())));
        log.warn("Validation failed on {}: {}", webRequest.getDescription(false), errors);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.BAD_REQUEST,
                messageFor(MessageKeys.ERROR_VALIDATION, "Validation Error", locale),
                errors));
    }
}
