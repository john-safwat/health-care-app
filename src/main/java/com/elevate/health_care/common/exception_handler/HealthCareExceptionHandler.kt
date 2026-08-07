package com.elevate.health_care.common.exception_handler

import com.elevate.health_care.common.respose.ResponseUtils
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.context.request.WebRequest

private val log = LoggerFactory.getLogger(HealthCareExceptionHandler::class.java)

/**
 * Global error handler that maps thrown exceptions to the [ResponseUtils.Fail]
 * envelope. Every handler logs the request path (server-side only, never in the
 * response body) and returns a generic client-facing message; raw exception
 * messages and stack traces never reach the client (see CLAUDE.md §10 / §11).
 */
@RestControllerAdvice
class HealthCareExceptionHandler {

    @ExceptionHandler(Exception::class)
    fun handleException(exception: Exception, webRequest: WebRequest): ResponseEntity<ResponseUtils<Any?>> {
        log.error("Unhandled exception on {}", webRequest.getDescription(false), exception)
        return ResponseUtils.fail<Any?>(
            status = HttpStatus.INTERNAL_SERVER_ERROR,
            message = "An unexpected error occurred.",
        ).toResponseEntity()
    }

    @ExceptionHandler(AuthenticationException::class)
    fun handleAuthenticationException(
        exception: AuthenticationException,
        webRequest: WebRequest,
    ): ResponseEntity<ResponseUtils<Any?>> {
        log.warn("Authentication failed on {}: {}", webRequest.getDescription(false), exception.message)
        return ResponseUtils.fail<Any?>(
            status = HttpStatus.UNAUTHORIZED,
            message = "Authentication failed.",
        ).toResponseEntity()
    }

    @ExceptionHandler(AccessDeniedException::class)
    fun handleAccessDeniedException(
        exception: AccessDeniedException,
        webRequest: WebRequest,
    ): ResponseEntity<ResponseUtils<Any?>> {
        log.warn("Access denied on {}: {}", webRequest.getDescription(false), exception.message)
        return ResponseUtils.fail<Any?>(
            status = HttpStatus.FORBIDDEN,
            message = "Access denied: you don't have permission to access this resource.",
        ).toResponseEntity()
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidationException(
        exception: MethodArgumentNotValidException,
        webRequest: WebRequest,
    ): ResponseEntity<ResponseUtils<Any?>> {
        val errors = exception.allErrors.mapNotNull { it.defaultMessage }
        log.warn("Validation failed on {}: {}", webRequest.getDescription(false), errors)
        return ResponseUtils.fail<Any?>(
            status = HttpStatus.BAD_REQUEST,
            message = "Validation Error",
            errors = errors,
        ).toResponseEntity()
    }
}