package com.elevate.health_care.common.exception_handler;

import com.elevate.health_care.common.exception.DuplicateResourceException;
import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.respose.BaseResponseBody;
import io.jsonwebtoken.JwtException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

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

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleValidationException(
            MethodArgumentNotValidException exception, WebRequest webRequest, Locale locale) {
        List<String> errors = exception.getAllErrors().stream()
                .map(Object::toString)
                .toList();
        log.warn("Validation failed on {}: {}", webRequest.getDescription(false), errors);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.BAD_REQUEST,
                messageFor(MessageKeys.ERROR_VALIDATION, "Validation Error", locale),
                errors));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleMethodValidationException(
            HandlerMethodValidationException exception, WebRequest webRequest, Locale locale) {
        List<String> errors = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream())
                .map(MessageSourceResolvable::getDefaultMessage)
                .filter(Objects::nonNull)
                .toList();
        log.warn("Validation failed on {}: {}", webRequest.getDescription(false), errors);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.BAD_REQUEST,
                messageFor(MessageKeys.ERROR_VALIDATION, "Validation Error", locale),
                errors));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleTypeMismatchException(
            MethodArgumentTypeMismatchException exception, WebRequest webRequest, Locale locale) {
        log.warn("Invalid request value on {}: {}", webRequest.getDescription(false), exception.getMessage());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.BAD_REQUEST,
                messageFor(MessageKeys.ERROR_VALIDATION, "Validation Error", locale),
                List.of("Invalid value for parameter '" + exception.getName() + "'")));
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleDuplicateResource(
            DuplicateResourceException exception, WebRequest webRequest, Locale locale) {
        log.warn("Conflict on {}: {}", webRequest.getDescription(false), exception.getMessage());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.CONFLICT,
                messageFor(exception.getMessageKey(), exception.getMessage(), locale),
                null));
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleNotFound(
            EntityNotFoundException exception, WebRequest webRequest, Locale locale) {
        log.warn("Resource not found on {}: {}", webRequest.getDescription(false), exception.getMessage());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.NOT_FOUND,
                messageFor(exception.getMessageKey(), exception.getMessage(), locale),
                null));
    }

    @ExceptionHandler(JwtException.class)
    public ResponseEntity<BaseResponseBody<Object>> handleJwtException(
            JwtException exception, WebRequest webRequest, Locale locale) {
        log.warn("Invalid token on {}: {}", webRequest.getDescription(false), exception.getMessage());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.fail(
                HttpStatus.UNAUTHORIZED,
                messageFor(MessageKeys.ERROR_UNAUTHORIZED, "Authentication failed.", locale),
                null));
    }
}
