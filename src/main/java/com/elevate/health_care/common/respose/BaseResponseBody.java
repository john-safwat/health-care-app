package com.elevate.health_care.common.respose;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Closed hierarchy of response bodies returned by every controller and the
 * global exception handler, plus the static factories used to build them.
 * {@link Success} carries the response data; {@link Fail} carries an optional
 * list of field/bean-validation error messages.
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
 * <p>{@link #success(Object, String, HttpStatus)} / {@link #fail(HttpStatus, String, List)}
 * are the primary public API for the common case (a known {@link HttpStatus} + a
 * message); {@link #toResponseEntity(BaseResponseBody)} wraps the result for a
 * controller to return. Each record also exposes a hand-written {@code Builder<T>}
 * for the rarer case where a controller wants to construct a response across
 * multiple steps ({@code Success.<T>builder()...build()} / {@code Fail.<T>builder()...build()}) —
 * its {@code toResponseEntity()} terminal method builds and wraps in one call
 * ({@code Success.<T>builder()...toResponseEntity()}), instead of nesting
 * {@code build()} inside the static {@code toResponseEntity(...)}. Both paths
 * produce the same wire format.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public sealed interface BaseResponseBody<T> permits BaseResponseBody.Success, BaseResponseBody.Fail {

    int code();

    HttpStatus status();

    String message();

    /**
     * A successful response. {@code data} is null only for 204-style no-content successes.
     */
    static <T> Success<T> success(T data, String message, HttpStatus status) {
        return new Success<>(status.value(), status, message, data);
    }

    /**
     * A failed response. {@code errors} carries field/bean-validation messages when available.
     */
    static <T> Fail<T> fail(HttpStatus status, String message, List<FieldError> errors) {
        return new Fail<>(status.value(), status, message, errors);
    }

    /**
     * Convenience for controllers: returns the right HTTP status with this body.
     */
    static <T> ResponseEntity<BaseResponseBody<T>> toResponseEntity(BaseResponseBody<T> body) {
        return ResponseEntity.status(body.status()).body(body);
    }

    /**
     * Shared {@code code}/{@code status}/{@code message} fields and fluent setters for
     * {@link Success.Builder} and {@link Fail.Builder}, which each add only the one field
     * unique to their record ({@code data} / {@code errors}). {@code B} is the concrete
     * builder subtype so the fluent setters below return the right type for continued chaining.
     */
    abstract class Builder<T, B extends Builder<T, B>> {
        protected int code;
        protected HttpStatus status;
        protected String message;

        @SuppressWarnings("unchecked")
        private B self() {
            return (B) this;
        }

        public B code(int code) {
            this.code = code;
            return self();
        }

        public B status(HttpStatus status) {
            this.status = status;
            return self();
        }

        public B message(String message) {
            this.message = message;
            return self();
        }

        public abstract BaseResponseBody<T> build();

        /**
         * Terminal shortcut for controllers: builds the body and wraps it in a
         * {@link ResponseEntity} in one call, instead of
         * {@code BaseResponseBody.toResponseEntity(builder.build())}.
         */
        public final ResponseEntity<BaseResponseBody<T>> toResponseEntity() {
            return BaseResponseBody.toResponseEntity(build());
        }
    }

    /**
     * A successful response. {@code data} is null only for 204-style no-content successes.
     */
    record Success<T>(int code, HttpStatus status, String message, T data) implements BaseResponseBody<T> {

        /**
         * Entry point for incremental fluent construction, e.g.
         * {@code Success.<String>builder().status(HttpStatus.OK).data("hi").message("hi").toResponseEntity()}.
         */
        public static <T> Builder<T> builder() {
            return Builder.builder();
        }

        /**
         * Hand-written builder for {@link Success}. The record's canonical constructor remains
         * the source of truth; this builder is a convenience for callers that prefer
         * incremental fluent construction. {@code build()} does not validate field invariants
         * (non-null {@code status} / non-blank {@code message}) — that responsibility stays
         * with whichever code constructs the builder, the same as with the canonical
         * constructor or the {@link BaseResponseBody#success} factory.
         */
        public static final class Builder<T> extends BaseResponseBody.Builder<T, Builder<T>> {
            private T data;

            private Builder() {
            }

            public static <T> Builder<T> builder() {
                return new Builder<>();
            }

            public Builder<T> data(T data) {
                this.data = data;
                return this;
            }

            @Override
            public Success<T> build() {
                return new Success<>(code, status, message, data);
            }
        }
    }

    /**
     * A failed response. {@code errors} carries field/bean-validation messages when available.
     */
    record Fail<T>(int code, HttpStatus status, String message, List<FieldError> errors) implements BaseResponseBody<T> {

        /**
         * Entry point for incremental fluent construction, e.g.
         * {@code Fail.<Void>builder().status(HttpStatus.BAD_REQUEST).errors(errors).message(msg).toResponseEntity()}.
         */
        public static <T> Builder<T> builder() {
            return Builder.builder();
        }

        /**
         * Hand-written builder for {@link Fail}. See {@link Success.Builder} for the rationale;
         * the same construction / no-validation rules apply.
         */
        public static final class Builder<T> extends BaseResponseBody.Builder<T, Builder<T>> {
            private List<FieldError> errors;

            private Builder() {
            }

            public static <T> Builder<T> builder() {
                return new Builder<>();
            }

            public Builder<T> errors(List<FieldError> errors) {
                this.errors = errors;
                return this;
            }

            @Override
            public Fail<T> build() {
                return new Fail<>(code, status, message, errors);
            }
        }
    }
}
