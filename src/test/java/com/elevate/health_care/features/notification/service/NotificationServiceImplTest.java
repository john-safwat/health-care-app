package com.elevate.health_care.features.notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.notification.dto.NotificationResponse;
import com.elevate.health_care.features.notification.dto.UnreadCountResponse;
import com.elevate.health_care.features.notification.entity.Notification;
import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.mapper.NotificationMapper;
import com.elevate.health_care.features.notification.repository.NotificationRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationMapper notificationMapper;
    private NotificationServiceImpl notificationService;

    @BeforeEach
    void setUp() {
        notificationMapper = Mappers.getMapper(NotificationMapper.class);
        notificationService = new NotificationServiceImpl(notificationRepository, notificationMapper);
    }

    @Test
    void sendNotification_createsAndReturnsResponse() {
        UUID recipientId = UUID.randomUUID();
        UUID refId = UUID.randomUUID();

        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> {
            Notification n = i.getArgument(0);
            n.setId(UUID.randomUUID());
            return n;
        });

        NotificationResponse response = notificationService.sendNotification(
                recipientId,
                "Test Title",
                "Test Message",
                NotificationType.APPOINTMENT_BOOKED,
                refId
        );

        assertNotNull(response.id());
        assertEquals(recipientId, response.recipientId());
        assertEquals("Test Title", response.title());
        assertEquals("Test Message", response.message());
        assertEquals(NotificationType.APPOINTMENT_BOOKED, response.notificationType());
        assertFalse(response.isRead());
    }

    @Test
    void listMyNotifications_returnsList() {
        UUID recipientId = UUID.randomUUID();

        Notification n = new Notification();
        n.setId(UUID.randomUUID());
        n.setRecipientId(recipientId);
        n.setTitle("Title");
        n.setMessage("Msg");
        n.setRead(false);

        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(0, 10);
        when(notificationRepository.findByRecipientIdOrderByCreatedAtDesc(recipientId, pageable))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(n)));

        org.springframework.data.domain.Page<NotificationResponse> list =
                notificationService.listMyNotifications(recipientId, false, pageable);

        assertEquals(1, list.getContent().size());
        assertEquals(n.getId(), list.getContent().get(0).id());
    }

    @Test
    void getUnreadCount_returnsCount() {
        UUID recipientId = UUID.randomUUID();
        when(notificationRepository.countByRecipientIdAndIsReadFalse(recipientId)).thenReturn(5L);

        UnreadCountResponse response = notificationService.getUnreadCount(recipientId);
        assertEquals(5L, response.unreadCount());
    }

    @Test
    void markAsRead_whenOwned_updatesReadState() {
        UUID recipientId = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();

        Notification n = new Notification();
        n.setId(notificationId);
        n.setRecipientId(recipientId);
        n.setTitle("Title");
        n.setMessage("Msg");
        n.setRead(false);

        when(notificationRepository.findById(notificationId)).thenReturn(Optional.of(n));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));

        NotificationResponse response = notificationService.markAsRead(recipientId, notificationId);

        assertTrue(response.isRead());
        assertNotNull(response.readAt());
    }

    @Test
    void markAsRead_whenNotOwned_throwsEntityNotFoundException() {
        UUID recipientId = UUID.randomUUID();
        UUID otherUser = UUID.randomUUID();
        UUID notificationId = UUID.randomUUID();

        Notification n = new Notification();
        n.setId(notificationId);
        n.setRecipientId(otherUser);

        when(notificationRepository.findById(notificationId)).thenReturn(Optional.of(n));

        assertThrows(EntityNotFoundException.class, () -> notificationService.markAsRead(recipientId, notificationId));
    }

    @Test
    void markAllAsRead_savesAllUnreadAsRead() {
        UUID recipientId = UUID.randomUUID();

        Notification n1 = new Notification();
        n1.setId(UUID.randomUUID());
        n1.setRecipientId(recipientId);
        n1.setRead(false);

        Notification n2 = new Notification();
        n2.setId(UUID.randomUUID());
        n2.setRecipientId(recipientId);
        n2.setRead(false);

        when(notificationRepository.findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(recipientId))
                .thenReturn(List.of(n1, n2));

        notificationService.markAllAsRead(recipientId);

        assertTrue(n1.isRead());
        assertTrue(n2.isRead());
        verify(notificationRepository).saveAll(List.of(n1, n2));
    }
}
