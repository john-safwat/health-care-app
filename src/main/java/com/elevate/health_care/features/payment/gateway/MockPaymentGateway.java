package com.elevate.health_care.features.payment.gateway;

import com.elevate.health_care.features.payment.entity.PaymentStatus;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(name = "customPaymentGateway")
public class MockPaymentGateway implements PaymentGateway {

    @Override
    public PaymentGatewayChargeResponse charge(PaymentGatewayChargeRequest request) {
        String txRef = "txn_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        return new PaymentGatewayChargeResponse(true, txRef, PaymentStatus.COMPLETED, null);
    }

    @Override
    public PaymentGatewayRefundResponse refund(PaymentGatewayRefundRequest request) {
        return new PaymentGatewayRefundResponse(true, PaymentStatus.REFUNDED, null);
    }
}
