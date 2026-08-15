package com.elevate.health_care.common.validation;

import com.elevate.health_care.common.config.PasswordPolicyProperties;
import com.elevate.health_care.common.i18n.MessageKeys;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;

/**
 * Validates a {@link SecurePassword}-annotated field:
 * <ol>
 *   <li><b>Max length</b> — {@code <= 72} characters, the hard limit
 *       {@code BCryptPasswordEncoder} enforces on the raw password at hash time (it throws
 *       {@code IllegalArgumentException} beyond that). Checked first, before complexity, so an
 *       oversized password fails validation (400) instead of the encoder throwing later (500).
 *       Failure uses {@code {validation.password.tooLong}}.</li>
 *   <li><b>Complexity</b> — length {@code >= 10} and at least one upper-case, one lower-case,
 *       one digit, and one non-alphanumeric character. Failure uses the constraint's default
 *       message {@code {validation.password.weak}}.</li>
 *   <li><b>Compromise check</b> — delegates to the existing
 *       {@link CompromisedPasswordChecker} bean ({@code HaveIBeenPwnedRestApiPasswordChecker},
 *       which calls the HIBP range API with only the first 5 hex chars of the password's SHA-1).
 *       If the password is reported compromised, the default violation is replaced with one
 *       carrying {@code {validation.password.compromised}}.</li>
 * </ol>
 *
 * <p>If the HIBP lookup throws (network/timeout), behaviour is driven by
 * {@code app.password.pwned-check.fail-open}: {@code true} (the default) logs a warning and
 * <b>allows</b> the password so an outage does not block registration; {@code false} rejects
 * it (conservative). Note: the built-in {@code HaveIBeenPwnedRestApiPasswordChecker} uses its
 * own HTTP client whose timeout is not configurable from here, so the "~2s" target is a
 * best-effort expectation rather than a hard guarantee — this was an accepted trade-off for
 * reusing the existing bean instead of running a second HIBP client (CLAUDE.md §17 reuse).
 *
 * <p>Dependency injection works because Spring's {@code SpringConstraintValidatorFactory}
 * instantiates the validator through the application context; no {@code @Component} needed.
 */
@Slf4j
public class SecurePasswordValidator implements ConstraintValidator<SecurePassword, CharSequence> {

    private static final int MIN_LENGTH = 10;
    // BCryptPasswordEncoder rejects (IllegalArgumentException) any raw password over 72 bytes at
    // encode() time — reject it here first so an oversized password fails validation cleanly
    // (400) instead of the encoder throwing further into the registration flow (500).
    private static final int MAX_LENGTH = 72;

    private final CompromisedPasswordChecker compromisedPasswordChecker;
    private final PasswordPolicyProperties passwordPolicy;

    public SecurePasswordValidator() {
        this(password -> new CompromisedPasswordDecision(false), new PasswordPolicyProperties(true));
    }

    public SecurePasswordValidator(CompromisedPasswordChecker compromisedPasswordChecker, PasswordPolicyProperties passwordPolicy) {
        this.compromisedPasswordChecker = compromisedPasswordChecker;
        this.passwordPolicy = passwordPolicy;
    }

    @Override
    public boolean isValid(CharSequence value, ConstraintValidatorContext context) {
        // null is left to @NotNull/@NotBlank — never fail here for a null value.
        if (value == null) {
            return true;
        }
        String password = value.toString();

        if (password.length() > MAX_LENGTH) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate("{" + MessageKeys.VALIDATION_PASSWORD_TOO_LONG + "}")
                    .addConstraintViolation();
            return false;
        }

        if (!meetsComplexity(password)) {
            // Default constraint violation (message {validation.password.weak}) is used.
            return false;
        }

        try {
            CompromisedPasswordDecision decision = compromisedPasswordChecker.check(password);
            if (decision != null && decision.isCompromised()) {
                addCompromisedViolation(context);
                return false;
            }
            return true;
        } catch (Exception ex) {
            if (passwordPolicy.failOpen()) {
                log.warn("HaveIBeenPwned compromised-password check failed; failing open "
                        + "(allowing) per app.password.pwned-check.fail-open=true", ex);
                return true;
            }
            log.warn("HaveIBeenPwned compromised-password check failed; failing closed "
                    + "(rejecting) per app.password.pwned-check.fail-open=false", ex);
            addCompromisedViolation(context);
            return false;
        }
    }

    private boolean meetsComplexity(String password) {
        if (password.length() < MIN_LENGTH) {
            return false;
        }
        boolean upper = false;
        boolean lower = false;
        boolean digit = false;
        boolean special = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isUpperCase(c)) {
                upper = true;
            } else if (Character.isLowerCase(c)) {
                lower = true;
            } else if (Character.isDigit(c)) {
                digit = true;
            } else {
                special = true; // any non-alphanumeric counts as a special character
            }
        }
        return upper && lower && digit && special;
    }

    private void addCompromisedViolation(ConstraintValidatorContext context) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate("{" + MessageKeys.VALIDATION_PASSWORD_COMPROMISED + "}")
                .addConstraintViolation();
    }
}