package com.elevate.health_care.features.notification.event;

import com.elevate.health_care.features.notification.entity.NotificationType;
import java.util.UUID;

public record AppointmentDomainEvent(
        UUID reservationId,
        UUID patientId,
        UUID doctorId,
        UUID clinicId,
        NotificationType eventType,
        String message
) {}
