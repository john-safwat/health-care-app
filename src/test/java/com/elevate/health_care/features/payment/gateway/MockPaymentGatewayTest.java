package com.elevate.health_care.features.payment.gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.elevate.health_care.features.payment.entity.PaymentMethod;
import com.elevate.health_care.features.payment.entity.PaymentStatus;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MockPaymentGatewayTest {

    private MockPaymentGateway paymentGateway;

    @BeforeEach
    void setUp() {
        paymentGateway = new MockPaymentGateway();
    }

    @Test
    void charge_returnsSuccessfulCompletedResponseWithTransactionRef() {
        PaymentGatewayChargeRequest request = new PaymentGatewayChargeRequest(
                UUID.randomUUID(),
                UUID.randomUUID(),
                BigDecimal.valueOf(250),
                "EGP",
                PaymentMethod.CREDIT_CARD
        );

        PaymentGatewayChargeResponse response = paymentGateway.charge(request);

        assertTrue(response.success());
        assertEquals(PaymentStatus.COMPLETED, response.status());
        assertNotNull(response.transactionReference());
        assertTrue(response.transactionReference().startsWith("txn_"));
    }

    @Test
    void refund_returnsSuccessfulRefundedResponse() {
        PaymentGatewayRefundRequest request = new PaymentGatewayRefundRequest(
                UUID.randomUUID(),
                "txn_1234567890abcdef",
                BigDecimal.valueOf(250),
                "Customer requested cancellation"
        );

        PaymentGatewayRefundResponse response = paymentGateway.refund(request);

        assertTrue(response.success());
        assertEquals(PaymentStatus.REFUNDED, response.status());
    }
}
