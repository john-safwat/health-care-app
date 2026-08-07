package com.elevate.health_care.common.exception_handler

import com.elevate.health_care.common.i18n.MessageKeys
import com.elevate.health_care.common.respose.ResponseUtils
import org.slf4j.LoggerFactory
import org.springframework.context.MessageSource
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest
import java.util.Locale

private val log = LoggerFactory.getLogger(HealthCareExceptionHandler::class.java)

/**
 * Global error handler that maps thrown exceptions to the [ResponseUtils.Fail]
 * envelope. Every handler logs the request path (server-side only, never in the
 * response body) and returns a generic client-facing message; raw exception
 * messages and stack traces never reach the client (see CLAUDE.md §10 / §11).
 *
 * Client-facing messages are resolved from [messageSource] using the request's
 * `Accept-Language`-derived [Locale] (see common/config/LocalizationConfig.kt),
 * with the historical English string passed as the default so a missing/malformed
 * message key degrades to that text instead of failing the response.
 */
@RestControllerAdvice
class HealthCareExceptionHandler(private val messageSource: MessageSource) {

    /** [MessageSource.getMessage] is nullable only because `defaultMessage` itself could be null; ours never is. */
    private fun messageFor(key: String, defaultMessage: String, locale: Locale): String =
        messageSource.getMessage(key, null, defaultMessage, locale) ?: defaultMessage

    @ExceptionHandler(Exception::class)
    fun handleException(
        exception: Exception,
        webRequest: WebRequest,
        locale: Locale,
    ): ResponseEntity<ResponseUtils<Any?>> {
        log.error("Unhandled exception on {}", webRequest.getDescription(false), exception)
        return ResponseUtils.fail<Any?>(
            status = HttpStatus.INTERNAL_SERVER_ERROR,
            message = messageFor(MessageKeys.ERROR_UNEXPECTED, "An unexpected error occurred.", locale),
        ).toResponseEntity()
    }

    @ExceptionHandler(AuthenticationException::class)
    fun handleAuthenticationException(
        exception: AuthenticationException,
        webRequest: WebRequest,
        locale: Locale,
    ): ResponseEntity<ResponseUtils<Any?>> {
        log.warn("Authentication failed on {}: {}", webRequest.getDescription(false), exception.message)
        return ResponseUtils.fail<Any?>(
            status = HttpStatus.UNAUTHORIZED,
            message = messageFor(MessageKeys.ERROR_UNAUTHORIZED, "Authentication failed.", locale),
        ).toResponseEntity()
    }

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDeniedException(
        exception: AccessDeniedException,
        webRequest: WebRequest,
        locale: Locale,
    ): ResponseEntity<ResponseUtils<Any?>> {
        log.warn("Access denied on {}: {}", webRequest.getDescription(false), exception.message)
        return ResponseUtils.fail<Any?>(
            status = HttpStatus.FORBIDDEN,
            message = messageFor(
                MessageKeys.ERROR_FORBIDDEN,
                "Access denied: you don't have permission to access this resource.",
                locale,
            ),
        ).toResponseEntity()
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidationException(
        exception: MethodArgumentNotValidException,
        webRequest: WebRequest,
        locale: Locale,
    ): ResponseEntity<ResponseUtils<Any?>> {
        val errors = exception.allErrors.mapNotNull { it.defaultMessage }
        log.warn("Validation failed on {}: {}", webRequest.getDescription(false), errors)
        return ResponseUtils.fail<Any?>(
            status = HttpStatus.BAD_REQUEST,
            message = messageFor(MessageKeys.ERROR_VALIDATION, "Validation Error", locale),
            errors = errors,
        ).toResponseEntity()
    }
}