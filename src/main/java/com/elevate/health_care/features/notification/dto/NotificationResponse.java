package com.elevate.health_care.features.notification.dto;

import com.elevate.health_care.features.notification.entity.NotificationType;
import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        UUID recipientId,
        String title,
        String message,
        NotificationType notificationType,
        UUID referenceId,
        boolean isRead,
        Instant readAt,
        Instant createdAt
) {}
