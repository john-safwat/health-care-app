package com.elevate.health_care.common.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.config.PasswordPolicyProperties;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import java.lang.reflect.Field;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.password.CompromisedPasswordChecker;
import org.springframework.security.authentication.password.CompromisedPasswordDecision;

/**
 * Unit tests for {@link SecurePasswordValidator}. The HIBP lookup is stubbed by mocking
 * {@link CompromisedPasswordChecker}; no network is made. A fixture field annotated
 * {@link SecurePassword @SecurePassword} supplies the constraint metadata for
 * {@code initialize(...)}.
 */
@ExtendWith(MockitoExtension.class)
class SecurePasswordValidatorTest {

    /** Fixture carrying the {@link SecurePassword} annotation for {@code initialize(...)}. */
    @SuppressWarnings("unused")
    private static final class Fixture {
        @SecurePassword
        String password;
    }

    @Mock
    private CompromisedPasswordChecker compromisedPasswordChecker;
    @Mock
    private ConstraintValidatorContext context;
    @Mock
    private ConstraintViolationBuilder violationBuilder;

    private SecurePasswordValidator validator;

    @BeforeEach
    void setUp() throws Exception {
        validator = new SecurePasswordValidator(
                compromisedPasswordChecker, new PasswordPolicyProperties(true));
        Field field = Fixture.class.getDeclaredField("password");
        validator.initialize(field.getAnnotation(SecurePassword.class));

        // The compromised branch builds a custom violation; stub the builder chain.
        lenient().when(context.buildConstraintViolationWithTemplate(anyString())).thenReturn(violationBuilder);
        lenient().when(violationBuilder.addConstraintViolation()).thenReturn(context);
    }

    @Test
    void weakPassword_isRejectedWithoutCallingHibp() {
        boolean valid = validator.isValid("weak", context);

        assertFalse(valid);
        verify(compromisedPasswordChecker, never()).check(anyString());
    }

    @Test
    void tooLongPassword_isRejectedWithoutCallingHibp() {
        // 110 chars, well past BCrypt's 72-byte hash-time limit, even though it "looks" complex.
        String tooLong = "A1!aaaaaaaa".repeat(10);

        boolean valid = validator.isValid(tooLong, context);

        assertFalse(valid);
        verify(compromisedPasswordChecker, never()).check(anyString());
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("{validation.password.tooLong}");
    }

    @Test
    void strongUniquePassword_isAccepted() {
        when(compromisedPasswordChecker.check(anyString()))
                .thenReturn(new CompromisedPasswordDecision(false));

        boolean valid = validator.isValid("Str0ng!Passw0rd", context);

        assertTrue(valid);
    }

    @Test
    void knownCompromisedPassword_isRejectedWithCompromisedMessage() {
        when(compromisedPasswordChecker.check(anyString()))
                .thenReturn(new CompromisedPasswordDecision(true));

        boolean valid = validator.isValid("Str0ng!Passw0rd", context);

        assertFalse(valid);
        verify(context).disableDefaultConstraintViolation();
        verify(context).buildConstraintViolationWithTemplate("{validation.password.compromised}");
    }

    @Test
    void hibpFailure_failsOpenWhenConfigured() {
        when(compromisedPasswordChecker.check(anyString()))
                .thenThrow(new RuntimeException("HIBP unreachable"));

        // fail-open=true (set in setUp) → the password is allowed despite the lookup failing.
        boolean valid = validator.isValid("Str0ng!Passw0rd", context);

        assertTrue(valid);
    }
}