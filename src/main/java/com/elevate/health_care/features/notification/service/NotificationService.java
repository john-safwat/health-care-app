package com.elevate.health_care.features.notification.service;

import com.elevate.health_care.features.notification.dto.NotificationResponse;
import com.elevate.health_care.features.notification.dto.UnreadCountResponse;
import com.elevate.health_care.features.notification.entity.NotificationType;
import java.util.List;
import java.util.UUID;

public interface NotificationService {

    NotificationResponse sendNotification(
            UUID recipientId, String title, String message, NotificationType type, UUID referenceId);

    List<NotificationResponse> listMyNotifications(UUID recipientId, Boolean unreadOnly);

    UnreadCountResponse getUnreadCount(UUID recipientId);

    NotificationResponse markAsRead(UUID recipientId, UUID notificationId);

    void markAllAsRead(UUID recipientId);
}
