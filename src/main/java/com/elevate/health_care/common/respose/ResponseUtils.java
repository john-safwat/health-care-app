package com.elevate.health_care.common.respose;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Static factories for {@link ResponseBody} envelopes. Controllers and the
 * global exception handler call {@link #success(Object, String, HttpStatus)} /
 * {@link #fail(HttpStatus, String, List)} and then {@link #toResponseEntity(ResponseBody)}
 * to obtain the {@link ResponseEntity} that Spring serialises to the wire.
 *
 * <p>These factories are the primary public API for the common case (a known
 * {@link HttpStatus} + a message + a payload). For callers that prefer
 * incremental fluent construction — typically controllers building a response
 * across multiple conditional branches — each record on
 * {@link ResponseBody} also exposes a hand-written {@code Builder<T>}:
 * {@code ResponseBody.Success.<T>builder()...build()} and
 * {@code ResponseBody.Fail.<T>builder()...build()}. Both paths produce the
 * same wire format; pick whichever reads better at the call site.
 *
 * <p>Public surface is byte-identical to the pre-conversion Kotlin version so
 * existing call sites carry over without changes.
 */
public final class ResponseUtils {
    /**
     * A successful response. {@code data} is null only for 204-style no-content successes.
     */
    public static <T> ResponseBody.Success<T> success(
            T data,
            String message,
            HttpStatus status) {
        return new ResponseBody.Success<>(status.value(), status, message, data);
    }

    /**
     * A failed response. {@code errors} carries field/bean-validation messages when available.
     */
    public static <T> ResponseBody.Fail<T> fail(
            HttpStatus status,
            String message,
            List<String> errors) {
        return new ResponseBody.Fail<>(status.value(), status, message, errors);
    }

    /**
     * Convenience for controllers: returns the right HTTP status with this body.
     */
    public static <T> ResponseEntity<ResponseBody<T>> toResponseEntity(ResponseBody<T> body) {
        return ResponseEntity.status(body.status()).body(body);
    }
}
