package com.elevate.health_care.common.respose;

/**
 * One Bean Validation field failure, carried in {@link BaseResponseBody.Fail#getErrors()}.
 * A list of these (rather than a flat list of strings) lets a client map a localized message
 * back to the offending field — the shape {@code HealthCareExceptionHandler} produces for a
 * {@code MethodArgumentNotValidException} (CLAUDE.md §10).
 */
public record FieldError(String field, String message) {
}