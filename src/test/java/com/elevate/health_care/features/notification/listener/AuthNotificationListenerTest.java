package com.elevate.health_care.features.notification.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.event.AuthDomainEvent;
import com.elevate.health_care.features.notification.messaging.MessageContext;
import com.elevate.health_care.features.notification.messaging.MessageDispatcher;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;

@ExtendWith(MockitoExtension.class)
class AuthNotificationListenerTest {

    @Mock
    private MessageDispatcher messageDispatcher;

    @Mock
    private MessageSource messageSource;

    private AuthNotificationListener listener;

    @BeforeEach
    void setUp() {
        listener = new AuthNotificationListener(messageDispatcher, messageSource);
    }

    @Test
    void onAuthEvent_login_dispatchesToMessageDispatcher() {
        UUID userId = UUID.randomUUID();
        when(messageSource.getMessage(eq("email.loginAlert.subject"), any(), anyString(), any(Locale.class)))
                .thenReturn("Security alert: new login to your account");
        when(messageSource.getMessage(eq("email.loginAlert.body"), any(), anyString(), any(Locale.class)))
                .thenReturn("Hello John Doe, you just signed in to your Elevate Health Care account.");

        AuthDomainEvent event = new AuthDomainEvent(
                userId,
                "user@example.com",
                "John Doe",
                NotificationType.AUTH_LOGIN,
                Locale.ENGLISH,
                Map.of("name", "John Doe")
        );

        listener.onAuthEvent(event);

        ArgumentCaptor<MessageContext> captor = ArgumentCaptor.forClass(MessageContext.class);
        verify(messageDispatcher).dispatch(captor.capture());

        MessageContext context = captor.getValue();
        assertEquals(userId, context.recipientId());
        assertEquals("user@example.com", context.recipientEmail());
        assertEquals("Security alert: new login to your account", context.subject());
        assertEquals("Hello John Doe, you just signed in to your Elevate Health Care account.", context.body());
        assertEquals(NotificationType.AUTH_LOGIN, context.type());
        assertEquals(Locale.ENGLISH, context.locale());
    }

    @Test
    void onAuthEvent_otp_dispatchesOtpContext() {
        UUID userId = UUID.randomUUID();
        when(messageSource.getMessage(eq("email.otp.subject"), any(), anyString(), any(Locale.class)))
                .thenReturn("Your password reset code");
        when(messageSource.getMessage(eq("email.otp.body"), any(), anyString(), any(Locale.class)))
                .thenReturn("Use the code below to reset your Elevate Health Care password.");

        AuthDomainEvent event = new AuthDomainEvent(
                userId,
                "patient@example.com",
                "Jane Doe",
                NotificationType.AUTH_PASSWORD_RESET_OTP,
                Locale.ENGLISH,
                Map.of("otpCode", "123456", "expiryMinutes", 10)
        );

        listener.onAuthEvent(event);

        ArgumentCaptor<MessageContext> captor = ArgumentCaptor.forClass(MessageContext.class);
        verify(messageDispatcher).dispatch(captor.capture());

        MessageContext context = captor.getValue();
        assertEquals(userId, context.recipientId());
        assertEquals("patient@example.com", context.recipientEmail());
        assertEquals("Your password reset code", context.subject());
        assertEquals(NotificationType.AUTH_PASSWORD_RESET_OTP, context.type());
        assertEquals("123456", context.templateVariables().get("otpCode"));
    }
}
