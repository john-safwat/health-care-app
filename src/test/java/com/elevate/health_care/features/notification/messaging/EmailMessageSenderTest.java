package com.elevate.health_care.features.notification.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.notification.config.MessagingProperties;
import com.elevate.health_care.features.notification.entity.NotificationType;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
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
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.IContext;

@ExtendWith(MockitoExtension.class)
class EmailMessageSenderTest {

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;
    @Mock
    private ObjectProvider<ITemplateEngine> templateEngineProvider;
    @Mock
    private JavaMailSender javaMailSender;
    @Mock
    private ITemplateEngine templateEngine;
    @Mock
    private UserDirectoryService userDirectoryService;

    private MessagingProperties messagingProperties;
    private EmailMessageSender emailMessageSender;

    @BeforeEach
    void setUp() {
        messagingProperties = new MessagingProperties();
        messagingProperties.setFromEmail("test@elevate.com");
        messagingProperties.getEmail().setEnabled(true);

        emailMessageSender = new EmailMessageSender(
                mailSenderProvider,
                templateEngineProvider,
                userDirectoryService,
                messagingProperties
        );
    }

    @Test
    void channel_returnsEmail() {
        assertEquals(MessageChannel.EMAIL, emailMessageSender.channel());
    }

    @Test
    void send_withPlainTextType_sendsSimpleMailMessage() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        when(templateEngineProvider.getIfAvailable()).thenReturn(templateEngine);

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
    void send_withAuthOtpType_rendersHtmlTemplateAndSendsMimeMessage() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(javaMailSender);
        when(templateEngineProvider.getIfAvailable()).thenReturn(templateEngine);

        MimeMessage mimeMessage = new MimeMessage(Session.getInstance(new Properties()));
        when(javaMailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("email/otp-code"), any(IContext.class))).thenReturn("<html>123456</html>");

        MessageContext context = new MessageContext(
                UUID.randomUUID(),
                "patient@example.com",
                "Password Reset Code",
                "Your code is 123456",
                NotificationType.AUTH_PASSWORD_RESET_OTP,
                null,
                Locale.ENGLISH,
                Map.of("otpCode", "123456", "expiryMinutes", 10)
        );

        emailMessageSender.send(context);

        verify(templateEngine).process(eq("email/otp-code"), any(IContext.class));
        verify(javaMailSender).send(mimeMessage);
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
