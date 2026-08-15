package com.elevate.health_care.features.payment.gateway;

import com.elevate.health_care.features.payment.entity.PaymentStatus;

public record PaymentGatewayRefundResponse(
        boolean success,
        PaymentStatus status,
        String errorMessage
) {
}
