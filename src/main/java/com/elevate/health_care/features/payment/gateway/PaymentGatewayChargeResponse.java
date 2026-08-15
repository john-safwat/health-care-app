package com.elevate.health_care.features.payment.gateway;

import com.elevate.health_care.features.payment.entity.PaymentStatus;

public record PaymentGatewayChargeResponse(
        boolean success,
        String transactionReference,
        PaymentStatus status,
        String errorMessage
) {
}
