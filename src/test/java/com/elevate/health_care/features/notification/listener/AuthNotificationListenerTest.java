package com.elevate.health_care.features.notification.listener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.event.AuthDomainEvent;
import com.elevate.health_care.features.notification.messaging.MessageContext;
import com.elevate.health_care.features.notification.messaging.MessageDispatcher;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthNotificationListenerTest {

    @Mock
    private MessageDispatcher messageDispatcher;

    private AuthNotificationListener listener;

    @BeforeEach
    void setUp() {
        listener = new AuthNotificationListener(messageDispatcher);
    }

    @Test
    void onAuthEvent_login_dispatchesToMessageDispatcher() {
        UUID userId = UUID.randomUUID();
        AuthDomainEvent event = new AuthDomainEvent(
                userId,
                "user@example.com",
                "John Doe",
                NotificationType.AUTH_LOGIN,
                "New Login Alert",
                "You logged in"
        );

        listener.onAuthEvent(event);

        ArgumentCaptor<MessageContext> captor = ArgumentCaptor.forClass(MessageContext.class);
        verify(messageDispatcher).dispatch(captor.capture());

        MessageContext context = captor.getValue();
        assertEquals(userId, context.recipientId());
        assertEquals("user@example.com", context.recipientEmail());
        assertEquals("New Login Alert", context.subject());
        assertEquals("You logged in", context.body());
        assertEquals(NotificationType.AUTH_LOGIN, context.type());
    }

    @Test
    void onAuthEvent_register_dispatchesWelcomeEmail() {
        UUID userId = UUID.randomUUID();
        AuthDomainEvent event = new AuthDomainEvent(
                userId,
                "patient@example.com",
                "Jane Doe",
                NotificationType.AUTH_REGISTER,
                "Welcome to Elevate Health Care",
                "Your account is ready"
        );

        listener.onAuthEvent(event);

        ArgumentCaptor<MessageContext> captor = ArgumentCaptor.forClass(MessageContext.class);
        verify(messageDispatcher).dispatch(captor.capture());

        MessageContext context = captor.getValue();
        assertEquals(userId, context.recipientId());
        assertEquals("patient@example.com", context.recipientEmail());
        assertEquals(NotificationType.AUTH_REGISTER, context.type());
    }
}
