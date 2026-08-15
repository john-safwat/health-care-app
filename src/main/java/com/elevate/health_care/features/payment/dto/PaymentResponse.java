package com.elevate.health_care.features.payment.dto;

import com.elevate.health_care.features.payment.entity.PaymentMethod;
import com.elevate.health_care.features.payment.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        UUID reservationId,
        UUID patientId,
        String patientName,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        String transactionReference,
        String refundReason,
        Instant createdAt,
        Instant updatedAt
) {}
