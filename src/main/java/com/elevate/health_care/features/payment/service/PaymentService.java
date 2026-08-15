package com.elevate.health_care.features.payment.service;

import com.elevate.health_care.features.payment.dto.CheckoutRequest;
import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.dto.RefundRequest;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PaymentService {

    PaymentResponse checkout(UUID patientId, CheckoutRequest request);

    Page<PaymentResponse> getMyPayments(UUID patientId, Pageable pageable);

    PaymentResponse getPaymentForReservation(UUID currentUserId, UUID reservationId);

    PaymentResponse refundPayment(UUID adminOrSystemId, UUID paymentId, RefundRequest request);

    Page<PaymentResponse> listAllPayments(Pageable pageable);
}
