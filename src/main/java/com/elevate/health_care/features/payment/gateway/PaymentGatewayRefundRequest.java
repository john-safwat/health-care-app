package com.elevate.health_care.features.payment.gateway;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentGatewayRefundRequest(
        UUID paymentId,
        String transactionReference,
        BigDecimal amount,
        String reason
) {
}
