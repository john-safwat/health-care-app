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
 * <p>Public surface is byte-identical to the pre-conversion Kotlin version so
 * existing call sites carry over without changes.
 */
public final class ResponseUtils {

    private ResponseUtils() {
        // not instantiable — static factories only
    }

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
