package com.elevate.health_care.features.notification.mapper;

import com.elevate.health_care.features.notification.dto.NotificationResponse;
import com.elevate.health_care.features.notification.entity.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    @Mapping(source = "read", target = "isRead")
    NotificationResponse toResponse(Notification notification);
}
