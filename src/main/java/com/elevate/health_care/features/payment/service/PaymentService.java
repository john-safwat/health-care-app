package com.elevate.health_care.features.payment.service;

import com.elevate.health_care.features.payment.dto.CheckoutRequest;
import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.dto.RefundRequest;
import java.util.List;
import java.util.UUID;

public interface PaymentService {

    PaymentResponse checkout(UUID patientId, CheckoutRequest request);

    List<PaymentResponse> getMyPayments(UUID patientId);

    PaymentResponse getPaymentForReservation(UUID currentUserId, UUID reservationId);

    PaymentResponse refundPayment(UUID adminOrSystemId, UUID paymentId, RefundRequest request);

    List<PaymentResponse> listAllPayments();
}
