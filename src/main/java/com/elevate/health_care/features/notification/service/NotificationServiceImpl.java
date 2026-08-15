package com.elevate.health_care.features.notification.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.notification.dto.NotificationResponse;
import com.elevate.health_care.features.notification.dto.UnreadCountResponse;
import com.elevate.health_care.features.notification.entity.Notification;
import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.mapper.NotificationMapper;
import com.elevate.health_care.features.notification.repository.NotificationRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional
    public NotificationResponse sendNotification(
            UUID recipientId, String title, String message, NotificationType type, UUID referenceId) {
        Notification notification = new Notification();
        notification.setRecipientId(recipientId);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setNotificationType(type != null ? type : NotificationType.GENERAL);
        notification.setReferenceId(referenceId);
        notification.setRead(false);

        Notification saved = notificationRepository.save(notification);
        return notificationMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<NotificationResponse> listMyNotifications(
            UUID recipientId, Boolean unreadOnly, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<Notification> page = (unreadOnly != null && unreadOnly)
                ? notificationRepository.findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(recipientId, pageable)
                : notificationRepository.findByRecipientIdOrderByCreatedAtDesc(recipientId, pageable);

        return page.map(notificationMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public UnreadCountResponse getUnreadCount(UUID recipientId) {
        long count = notificationRepository.countByRecipientIdAndIsReadFalse(recipientId);
        return new UnreadCountResponse(count);
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(UUID recipientId, UUID notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(EntityNotFoundException::new);

        if (!notification.getRecipientId().equals(recipientId)) {
            throw new EntityNotFoundException();
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }

        return notificationMapper.toResponse(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(UUID recipientId) {
        List<Notification> unread = notificationRepository
                .findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(recipientId);
        Instant now = Instant.now();
        for (Notification n : unread) {
            n.setRead(true);
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
    }
}
