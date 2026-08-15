package com.elevate.health_care.features.notification.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.notification.config.MessagingProperties;
import com.elevate.health_care.features.notification.entity.NotificationType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class EmailMessageSenderTest {

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;
    @Mock
    private JavaMailSender javaMailSender;
    @Mock
    private UserDirectoryService userDirectoryService;

    private MessagingProperties messagingProperties;
    private EmailMessageSender emailMessageSender;

    @BeforeEach
    void setUp() {
        messagingProperties = new MessagingProperties();
        messagingProperties.setFromEmail("test@elevate.com");
        messagingProperties.getEmail().setEnabled(true);

        emailMessageSender = new EmailMessageSender(mailSenderProvider, userDirectoryService, messagingProperties);
    }

    @Test
    void channel_returnsEmail() {
        assertEquals(MessageChannel.EMAIL, emailMessageSender.channel());
    }

    @Test
    void send_withExplicitRecipientEmail_sendsMailSuccessfully() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);

        MessageContext context = new MessageContext(
                UUID.randomUUID(),
                "patient@example.com",
                "Appointment Confirmed",
                "Your appointment has been confirmed",
                NotificationType.APPOINTMENT_CONFIRMED,
                UUID.randomUUID()
        );

        emailMessageSender.send(context);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertEquals("test@elevate.com", sent.getFrom());
        assertEquals("patient@example.com", sent.getTo()[0]);
        assertEquals("Appointment Confirmed", sent.getSubject());
        assertEquals("Your appointment has been confirmed", sent.getText());
    }

    @Test
    void send_resolvesEmailViaUserDirectory_whenNotProvidedInContext() {
        UUID recipientId = UUID.randomUUID();
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        when(userDirectoryService.getUserSummary(recipientId)).thenReturn(Optional.of(
                new UserSummaryResponse(recipientId, "John Doe", "john@example.com", "+201000000000", "PATIENT", Instant.now())
        ));

        MessageContext context = new MessageContext(
                recipientId,
                "Welcome",
                "Welcome to Elevate Health Care",
                NotificationType.GENERAL,
                null
        );

        emailMessageSender.send(context);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender).send(captor.capture());
        assertEquals("john@example.com", captor.getValue().getTo()[0]);
    }

    @Test
    void send_channelDisabled_doesNotSend() {
        messagingProperties.getEmail().setEnabled(false);

        MessageContext context = new MessageContext(
                UUID.randomUUID(),
                "patient@example.com",
                "Subject",
                "Body",
                NotificationType.GENERAL,
                null
        );

        emailMessageSender.send(context);
        verify(mailSenderProvider, never()).getIfAvailable();
    }
}
