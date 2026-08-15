package com.elevate.health_care.features.notification.listener;

import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.event.AuthDomainEvent;
import com.elevate.health_care.features.notification.messaging.MessageContext;
import com.elevate.health_care.features.notification.messaging.MessageDispatcher;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class AuthNotificationListener {

    private final MessageDispatcher messageDispatcher;
    private final MessageSource messageSource;

    @Async("notificationExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAuthEvent(AuthDomainEvent event) {
        if (event == null) return;

        Locale locale = event.locale() != null ? event.locale() : SupportedLocales.DEFAULT;
        Map<String, Object> templateVariables = event.templateVariables() != null ? event.templateVariables() : Map.of();

        String subject = resolveSubject(event.eventType(), locale);
        String body = resolveBody(event.eventType(), event.name(), templateVariables, locale);

        messageDispatcher.dispatch(new MessageContext(
                event.userId(),
                event.email(),
                subject,
                body,
                event.eventType(),
                null,
                locale,
                templateVariables
        ));
    }

    private String resolveSubject(NotificationType type, Locale locale) {
        if (type == null) {
            return "Notification";
        }
        return switch (type) {
            case AUTH_REGISTER -> messageSource.getMessage(
                    MessageKeys.EMAIL_WELCOME_SUBJECT, null, "Welcome to Elevate Health Care", locale);
            case AUTH_LOGIN -> messageSource.getMessage(
                    MessageKeys.EMAIL_LOGIN_ALERT_SUBJECT, null, "Security alert: new login to your account", locale);
            case AUTH_PASSWORD_RESET_OTP -> messageSource.getMessage(
                    MessageKeys.EMAIL_OTP_SUBJECT, null, "Your password reset code", locale);
            case AUTH_PASSWORD_RESET_SUCCESS -> messageSource.getMessage(
                    MessageKeys.EMAIL_PASSWORD_RESET_SUCCESS_SUBJECT, null, "Your password was changed", locale);
            default -> "Notification";
        };
    }

    private String resolveBody(NotificationType type, String name, Map<String, Object> templateVariables, Locale locale) {
        if (type == null) {
            return "";
        }
        String recipientName = (name != null && !name.isBlank()) ? name : "User";
        return switch (type) {
            case AUTH_REGISTER -> messageSource.getMessage(
                    MessageKeys.EMAIL_WELCOME_BODY, new Object[]{recipientName}, "Your account has been created successfully.", locale);
            case AUTH_LOGIN -> messageSource.getMessage(
                    MessageKeys.EMAIL_LOGIN_ALERT_BODY, new Object[]{recipientName}, "Hello " + recipientName + ", you just signed in to your Elevate Health Care account.", locale);
            case AUTH_PASSWORD_RESET_OTP -> {
                Object otpCode = templateVariables.getOrDefault("otpCode", "");
                String baseBody = messageSource.getMessage(
                        MessageKeys.EMAIL_OTP_BODY, null, "Use the code below to reset your Elevate Health Care password.", locale);
                yield baseBody + " Code: " + otpCode;
            }
            case AUTH_PASSWORD_RESET_SUCCESS -> messageSource.getMessage(
                    MessageKeys.EMAIL_PASSWORD_RESET_SUCCESS_BODY, new Object[]{recipientName}, "Hello " + recipientName + ", your password has been reset. If this wasn't you, contact support immediately.", locale);
            default -> "";
        };
    }
}

