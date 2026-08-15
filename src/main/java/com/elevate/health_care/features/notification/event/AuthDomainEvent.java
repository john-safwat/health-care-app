package com.elevate.health_care.features.notification.event;

import com.elevate.health_care.features.notification.entity.NotificationType;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public record AuthDomainEvent(
        UUID userId,
        String email,
        String name,
        NotificationType eventType,
        Locale locale,
        Map<String, Object> templateVariables
) {}

