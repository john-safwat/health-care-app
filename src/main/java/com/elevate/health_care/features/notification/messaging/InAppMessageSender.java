package com.elevate.health_care.features.notification.messaging;

import com.elevate.health_care.features.notification.entity.Notification;
import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class InAppMessageSender implements MessageSender {

    private final NotificationRepository notificationRepository;

    @Override
    public MessageChannel channel() {
        return MessageChannel.IN_APP;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void send(MessageContext context) {
        if (context.recipientId() == null) {
            log.warn("Cannot send in-app notification without recipientId: {}", context);
            return;
        }

        Notification notification = new Notification();
        notification.setRecipientId(context.recipientId());
        notification.setTitle(context.subject());
        notification.setMessage(context.body());
        notification.setNotificationType(context.type() != null ? context.type() : NotificationType.GENERAL);
        notification.setReferenceId(context.referenceId());
        notification.setRead(false);

        notificationRepository.save(notification);
        log.debug("In-app notification saved for recipientId [{}]", context.recipientId());
    }
}
