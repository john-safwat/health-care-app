package com.elevate.health_care.features.notification.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.elevate.health_care.features.notification.entity.Notification;
import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.repository.NotificationRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InAppMessageSenderTest {

    @Mock
    private NotificationRepository notificationRepository;

    private InAppMessageSender sender;

    @BeforeEach
    void setUp() {
        sender = new InAppMessageSender(notificationRepository);
    }

    @Test
    void channel_returnsInApp() {
        assertEquals(MessageChannel.IN_APP, sender.channel());
    }

    @Test
    void send_persistsNotificationRow() {
        UUID recipientId = UUID.randomUUID();
        UUID referenceId = UUID.randomUUID();
        MessageContext context = new MessageContext(
                recipientId,
                "Appointment Reminder",
                "Your appointment is tomorrow at 10 AM",
                NotificationType.APPOINTMENT_BOOKED,
                referenceId
        );

        sender.send(context);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());

        Notification saved = captor.getValue();
        assertEquals(recipientId, saved.getRecipientId());
        assertEquals("Appointment Reminder", saved.getTitle());
        assertEquals("Your appointment is tomorrow at 10 AM", saved.getMessage());
        assertEquals(NotificationType.APPOINTMENT_BOOKED, saved.getNotificationType());
        assertEquals(referenceId, saved.getReferenceId());
        assertFalse(saved.isRead());
    }

    @Test
    void send_nullRecipient_doesNotSave() {
        MessageContext context = new MessageContext(
                null,
                "Reminder",
                "Body text",
                NotificationType.GENERAL,
                null
        );

        sender.send(context);
        verify(notificationRepository, never()).save(any());
    }
}
