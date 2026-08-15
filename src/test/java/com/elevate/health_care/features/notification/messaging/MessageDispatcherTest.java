package com.elevate.health_care.features.notification.messaging;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.features.notification.config.MessagingProperties;
import com.elevate.health_care.features.notification.entity.NotificationType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MessageDispatcherTest {

    @Mock
    private MessageSender inAppSender;
    @Mock
    private MessageSender emailSender;
    @Mock
    private MessageSender pushSender;

    private MessagingProperties messagingProperties;
    private MessageDispatcher messageDispatcher;

    @BeforeEach
    void setUp() {
        when(inAppSender.channel()).thenReturn(MessageChannel.IN_APP);
        when(emailSender.channel()).thenReturn(MessageChannel.EMAIL);
        when(pushSender.channel()).thenReturn(MessageChannel.PUSH);

        messagingProperties = new MessagingProperties();
        messageDispatcher = new MessageDispatcher(
                List.of(inAppSender, emailSender, pushSender),
                messagingProperties
        );
    }

    @Test
    void dispatch_appointmentBooked_fansOutToInAppAndEmail() {
        MessageContext context = new MessageContext(
                UUID.randomUUID(),
                "patient@example.com",
                "Appointment Booked",
                "Your appointment has been booked",
                NotificationType.APPOINTMENT_BOOKED,
                UUID.randomUUID()
        );

        messageDispatcher.dispatch(context);

        verify(inAppSender).send(context);
        verify(emailSender).send(context);
        verify(pushSender, never()).send(any());
    }

    @Test
    void dispatch_oneSenderFails_otherSenderStillExecutes() {
        MessageContext context = new MessageContext(
                UUID.randomUUID(),
                "patient@example.com",
                "Appointment Booked",
                "Your appointment has been booked",
                NotificationType.APPOINTMENT_BOOKED,
                UUID.randomUUID()
        );

        doThrow(new RuntimeException("In-app database connection dropped")).when(inAppSender).send(context);

        // Does not throw and still invokes emailSender
        messageDispatcher.dispatch(context);

        verify(inAppSender).send(context);
        verify(emailSender).send(context);
    }
}
