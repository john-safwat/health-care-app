package com.elevate.health_care.common.validation;

import static java.lang.annotation.ElementType.ANNOTATION_TYPE;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

/**
 * Enforces the project's password policy: a minimum length of 10 and at least one upper-case,
 * one lower-case, one digit, and one special (non-alphanumeric) character, plus a check against
 * the HaveIBeenPwned "Pwned Passwords" range API via Spring Security's
 * {@link org.springframework.security.authentication.password.CompromisedPasswordChecker} (the
 * plaintext password never leaves the server — HIBP's range API is k-anonymity based).
 *
 * <p>The default message {@code {validation.password.weak}} covers the complexity failure; the
 * validator swaps in {@code {validation.password.compromised}} when the password is known-broken.
 * Applied to every registration DTO's {@code password} field; deliberately <em>not</em> applied
 * to {@code LoginRequest.password} — a stored password may predate the policy.
 *
 * <p>See {@link SecurePasswordValidator} for the fail-open behaviour on HIBP API failure.
 */
@Target({FIELD, PARAMETER, ANNOTATION_TYPE})
@Retention(RUNTIME)
@Documented
@Constraint(validatedBy = SecurePasswordValidator.class)
public @interface SecurePassword {

    String message() default "{validation.password.weak}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}