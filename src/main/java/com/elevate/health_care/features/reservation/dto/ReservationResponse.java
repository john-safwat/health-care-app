package com.elevate.health_care.features.reservation.dto;

import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.entity.ReservationType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record ReservationResponse(
        UUID id,
        UUID patientId,
        String patientName,
        String patientPhone,
        UUID dependentId,
        String dependentName,
        UUID doctorId,
        String doctorName,
        UUID clinicId,
        String clinicName,
        ReservationType reservationType,
        ReservationStatus status,
        LocalDate appointmentDate,
        LocalTime startTime,
        LocalTime endTime,
        BigDecimal price,
        String notes,
        String cancellationReason,
        String cancelledBy,
        Instant createdAt,
        Instant updatedAt
) {}
