package com.elevate.health_care.features.notification.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.notification.dto.NotificationResponse;
import com.elevate.health_care.features.notification.dto.UnreadCountResponse;
import com.elevate.health_care.features.notification.service.NotificationService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * In-app notification center for authenticated users across all roles.
 * Mapped at {@code /v1/notifications}.
 */
@RestController
@RequestMapping("/v1/notifications")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<BaseResponseBody<org.springframework.data.domain.Page<NotificationResponse>>> listMyNotifications(
            @AuthenticationPrincipal AppUser user,
            @RequestParam(required = false) Boolean unreadOnly,
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<NotificationResponse> response =
                notificationService.listMyNotifications(user.getId(), unreadOnly, pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<BaseResponseBody<UnreadCountResponse>> getUnreadCount(
            @AuthenticationPrincipal AppUser user) {
        UnreadCountResponse response = notificationService.getUnreadCount(user.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<BaseResponseBody<NotificationResponse>> markAsRead(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id) {
        NotificationResponse response = notificationService.markAsRead(user.getId(), id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Notification marked as read", HttpStatus.OK));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<BaseResponseBody<Void>> markAllAsRead(
            @AuthenticationPrincipal AppUser user) {
        notificationService.markAllAsRead(user.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(null, "All notifications marked as read", HttpStatus.OK));
    }
}
