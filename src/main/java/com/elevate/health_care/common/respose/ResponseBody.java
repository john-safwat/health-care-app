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
 *
 * <p>Each record exposes a hand-written {@code Builder<T>} so callers that need
 * incremental construction can use {@code Success.<T>builder()...build()} /
 * {@code Fail.<T>builder()...build()} instead of the positional canonical
 * constructor. The static factories on {@link ResponseUtils} are the primary
 * public API for the common case (a known {@link HttpStatus} + a message);
 * the builders are for the rarer case where a controller wants to construct
 * a response across multiple steps. Both paths produce the same wire format.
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

        /**
         * Hand-written builder for {@link Success}. The record's canonical constructor remains
         * the source of truth; this builder is a convenience for callers that prefer
         * incremental fluent construction. {@code build()} does not validate field invariants
         * (non-null {@code status} / non-blank {@code message}) — that responsibility stays
         * with whichever code constructs the builder, the same as with the canonical
         * constructor or the {@link ResponseUtils#success} factory.
         */
        public static final class Builder<T> {
            private int code;
            private HttpStatus status;
            private String message;
            private T data;

            private Builder() {
            }

            public static <T> Builder<T> builder() {
                return new Builder<>();
            }

            public Builder<T> code(int code) {
                this.code = code;
                return this;
            }

            public Builder<T> status(HttpStatus status) {
                this.status = status;
                return this;
            }

            public Builder<T> message(String message) {
                this.message = message;
                return this;
            }

            public Builder<T> data(T data) {
                this.data = data;
                return this;
            }

            public Success<T> build() {
                return new Success<>(code, status, message, data);
            }
        }
    }

    /**
     * A failed response. {@code errors} carries field/bean-validation messages when available.
     */
    record Fail<T>(int code, HttpStatus status, String message, List<String> errors) implements ResponseBody<T> {

        /**
         * Hand-written builder for {@link Fail}. See {@link Success.Builder} for the rationale;
         * the same construction / no-validation rules apply.
         */
        public static final class Builder<T> {
            private int code;
            private HttpStatus status;
            private String message;
            private List<String> errors;

            private Builder() {
            }

            public static <T> Builder<T> builder() {
                return new Builder<>();
            }

            public Builder<T> code(int code) {
                this.code = code;
                return this;
            }

            public Builder<T> status(HttpStatus status) {
                this.status = status;
                return this;
            }

            public Builder<T> message(String message) {
                this.message = message;
                return this;
            }

            public Builder<T> errors(List<String> errors) {
                this.errors = errors;
                return this;
            }

            public Fail<T> build() {
                return new Fail<>(code, status, message, errors);
            }
        }
    }
}
