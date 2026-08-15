package com.elevate.health_care.features.notification.messaging;

import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.notification.entity.NotificationType;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public record MessageContext(
        UUID recipientId,
        String recipientEmail,
        String subject,
        String body,
        NotificationType type,
        UUID referenceId,
        Locale locale,
        Map<String, Object> templateVariables
) {
    public MessageContext(UUID recipientId, String recipientEmail, String subject, String body, NotificationType type, UUID referenceId) {
        this(recipientId, recipientEmail, subject, body, type, referenceId, SupportedLocales.DEFAULT, Map.of());
    }

    public MessageContext(UUID recipientId, String subject, String body, NotificationType type, UUID referenceId) {
        this(recipientId, null, subject, body, type, referenceId, SupportedLocales.DEFAULT, Map.of());
    }
}

