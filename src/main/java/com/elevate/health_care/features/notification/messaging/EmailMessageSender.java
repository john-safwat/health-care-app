package com.elevate.health_care.features.notification.messaging;

import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.notification.config.MessagingProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailMessageSender implements MessageSender {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final UserDirectoryService userDirectoryService;
    private final MessagingProperties messagingProperties;

    @Override
    public MessageChannel channel() {
        return MessageChannel.EMAIL;
    }

    @Override
    public void send(MessageContext context) {
        if (!messagingProperties.getEmail().isEnabled()) {
            log.debug("Email messaging channel is disabled. Skipping message to [{}]", context.recipientId());
            return;
        }

        String recipientEmail = context.recipientEmail();
        if (recipientEmail == null || recipientEmail.isBlank()) {
            if (context.recipientId() != null) {
                recipientEmail = userDirectoryService.getUserSummary(context.recipientId())
                        .map(UserSummaryResponse::email)
                        .orElse(null);
            }
        }

        if (recipientEmail == null || recipientEmail.isBlank()) {
            log.warn("Cannot send email notification: No email address found for recipientId [{}]", context.recipientId());
            return;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("JavaMailSender bean is not available. Simulating email dispatch to [{}]: subject='{}'",
                    recipientEmail, context.subject());
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(messagingProperties.getFromEmail());
            message.setTo(recipientEmail);
            message.setSubject(context.subject());
            message.setText(context.body());

            mailSender.send(message);
            log.info("Email notification successfully sent to [{}] for subject '{}'", recipientEmail, context.subject());
        } catch (Exception ex) {
            log.error("Failed to send email notification to [{}]: {}", recipientEmail, ex.getMessage(), ex);
            // Do not rethrow - channel failure must be isolated
        }
    }
}
