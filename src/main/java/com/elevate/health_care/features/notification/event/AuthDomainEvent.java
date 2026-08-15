package com.elevate.health_care.features.notification.event;

import com.elevate.health_care.features.notification.entity.NotificationType;
import java.util.UUID;

public record AuthDomainEvent(
        UUID userId,
        String email,
        String name,
        NotificationType eventType,
        String subject,
        String message
) {}
