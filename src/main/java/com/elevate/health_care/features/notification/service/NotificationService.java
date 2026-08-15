package com.elevate.health_care.features.notification.service;

import com.elevate.health_care.features.notification.dto.NotificationResponse;
import com.elevate.health_care.features.notification.dto.UnreadCountResponse;
import com.elevate.health_care.features.notification.entity.NotificationType;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    NotificationResponse sendNotification(
            UUID recipientId, String title, String message, NotificationType type, UUID referenceId);

    Page<NotificationResponse> listMyNotifications(UUID recipientId, Boolean unreadOnly, Pageable pageable);

    UnreadCountResponse getUnreadCount(UUID recipientId);

    NotificationResponse markAsRead(UUID recipientId, UUID notificationId);

    void markAllAsRead(UUID recipientId);
}
