package com.elevate.health_care.features.payment.gateway;

public interface PaymentGateway {

    /**
     * Charges the customer via the underlying payment provider.
     */
    PaymentGatewayChargeResponse charge(PaymentGatewayChargeRequest request);

    /**
     * Refunds a prior completed charge via the underlying payment provider.
     */
    PaymentGatewayRefundResponse refund(PaymentGatewayRefundRequest request);
}
