package com.elevate.health_care.features.telemedicine.dto;

import java.time.Instant;
import java.util.UUID;

public record TelemedicineMessageResponse(
        UUID id,
        UUID sessionId,
        UUID senderId,
        String senderName,
        String content,
        String attachmentUrl,
        Instant sentAt,
        boolean isRead
) {}
