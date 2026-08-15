package com.elevate.health_care.features.payment.gateway;

import com.elevate.health_care.features.payment.entity.PaymentMethod;
import java.math.BigDecimal;
import java.util.UUID;

public record PaymentGatewayChargeRequest(
        UUID reservationId,
        UUID patientId,
        BigDecimal amount,
        String currency,
        PaymentMethod paymentMethod
) {
}
