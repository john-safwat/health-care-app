package com.elevate.health_care.features.notification.messaging;

import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.notification.config.MessagingProperties;
import com.elevate.health_care.features.notification.entity.NotificationType;
import jakarta.mail.internet.MimeMessage;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailMessageSender implements MessageSender {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final ObjectProvider<ITemplateEngine> templateEngineProvider;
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
            String templateName = resolveTemplateName(context.type());
            ITemplateEngine templateEngine = templateEngineProvider.getIfAvailable();

            if (templateName != null && templateEngine != null) {
                Locale locale = context.locale() != null ? context.locale() : SupportedLocales.DEFAULT;
                Context thymeleafContext = new Context(locale);
                if (context.templateVariables() != null) {
                    context.templateVariables().forEach(thymeleafContext::setVariable);
                }
                thymeleafContext.setVariable("subject", context.subject());
                thymeleafContext.setVariable("body", context.body());

                String htmlContent = templateEngine.process(templateName, thymeleafContext);

                MimeMessage mimeMessage = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
                helper.setFrom(messagingProperties.getFromEmail());
                helper.setTo(recipientEmail);
                helper.setSubject(context.subject());
                helper.setText(context.body(), htmlContent);

                mailSender.send(mimeMessage);
                log.info("HTML email notification successfully sent to [{}] for subject '{}'", recipientEmail, context.subject());
            } else {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(messagingProperties.getFromEmail());
                message.setTo(recipientEmail);
                message.setSubject(context.subject());
                message.setText(context.body());

                mailSender.send(message);
                log.info("Plain-text email notification successfully sent to [{}] for subject '{}'", recipientEmail, context.subject());
            }
        } catch (Exception ex) {
            log.error("Failed to send email notification to [{}]: {}", recipientEmail, ex.getMessage(), ex);
            // Do not rethrow - channel failure must be isolated
        }
    }

    private String resolveTemplateName(NotificationType type) {
        if (type == null) return null;
        return switch (type) {
            case AUTH_REGISTER -> "email/welcome";
            case AUTH_LOGIN -> "email/login-alert";
            case AUTH_PASSWORD_RESET_OTP -> "email/otp-code";
            case AUTH_PASSWORD_RESET_SUCCESS -> "email/password-reset-success";
            default -> null;
        };
    }
}
