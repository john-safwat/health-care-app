package com.elevate.health_care.common.respose;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * Closed hierarchy of response bodies returned by every controller and the
 * global exception handler. {@link Success} carries the response data;
 * {@link Fail} carries an optional list of field/bean-validation error messages.
 *
 * <p>The set of permitted subtypes is fixed at compile time via {@code sealed}
 * — adding a new response shape (e.g. an {@code Accepted} for 202) is a
 * deliberate, reviewed change rather than something any controller can introduce.
 *
 * <p>{@link JsonInclude.Include#NON_NULL} on the parent (inherited by the
 * records) keeps optional fields out of the wire format — a success with no
 * data (no-content style) serialises as {@code {code, status, message}}, a
 * fail with no errors serialises without the {@code errors} array.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public sealed interface ResponseBody<T> permits ResponseBody.Success, ResponseBody.Fail {

    int code();

    HttpStatus status();

    String message();

    /**
     * A successful response. {@code data} is null only for 204-style no-content successes.
     */
    record Success<T>(int code, HttpStatus status, String message, T data) implements ResponseBody<T> {
    }

    /**
     * A failed response. {@code errors} carries field/bean-validation messages when available.
     */
    record Fail<T>(int code, HttpStatus status, String message, List<String> errors) implements ResponseBody<T> {
    }
}
