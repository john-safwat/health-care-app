package com.elevate.health_care.features.payment.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.notification.entity.NotificationType;
import com.elevate.health_care.features.notification.event.AppointmentDomainEvent;
import com.elevate.health_care.features.payment.config.PaymentProperties;
import com.elevate.health_care.features.payment.dto.CheckoutRequest;
import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.dto.RefundRequest;
import com.elevate.health_care.features.payment.entity.Payment;
import com.elevate.health_care.features.payment.entity.PaymentStatus;
import com.elevate.health_care.features.payment.gateway.PaymentGateway;
import com.elevate.health_care.features.payment.gateway.PaymentGatewayChargeRequest;
import com.elevate.health_care.features.payment.gateway.PaymentGatewayChargeResponse;
import com.elevate.health_care.features.payment.gateway.PaymentGatewayRefundRequest;
import com.elevate.health_care.features.payment.gateway.PaymentGatewayRefundResponse;
import com.elevate.health_care.features.payment.mapper.PaymentMapper;
import com.elevate.health_care.features.payment.repository.PaymentRepository;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.service.ReservationService;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final ReservationService reservationService;
    private final UserDirectoryService userDirectoryService;
    private final PaymentGateway paymentGateway;
    private final PaymentProperties paymentProperties;
    private final PaymentMapper paymentMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public PaymentResponse checkout(UUID patientId, CheckoutRequest request) {
        ReservationResponse reservation = reservationService.getReservationDirect(request.reservationId());

        if (!reservation.patientId().equals(patientId)) {
            throw new EntityNotFoundException();
        }

        if (reservation.status() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot pay for a cancelled reservation.");
        }

        Optional<Payment> existingOpt = paymentRepository.findByReservationId(reservation.id());
        if (existingOpt.isPresent() && existingOpt.get().getPaymentStatus() == PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Payment for this reservation is already completed.");
        }

        String currency = (paymentProperties.getDefaultCurrency() != null && !paymentProperties.getDefaultCurrency().isBlank())
                ? paymentProperties.getDefaultCurrency()
                : "EGP";

        PaymentGatewayChargeRequest chargeRequest = new PaymentGatewayChargeRequest(
                reservation.id(),
                patientId,
                reservation.price(),
                currency,
                request.paymentMethod()
        );

        PaymentGatewayChargeResponse chargeResponse = paymentGateway.charge(chargeRequest);
        if (!chargeResponse.success()) {
            throw new IllegalStateException("Payment charge failed: " + chargeResponse.errorMessage());
        }

        Payment payment = existingOpt.orElseGet(Payment::new);
        payment.setReservationId(reservation.id());
        payment.setPatientId(patientId);
        payment.setAmount(reservation.price());
        payment.setCurrency(currency);
        payment.setPaymentMethod(request.paymentMethod());
        payment.setPaymentStatus(chargeResponse.status() != null ? chargeResponse.status() : PaymentStatus.COMPLETED);
        payment.setTransactionReference(chargeResponse.transactionReference());

        Payment savedPayment = paymentRepository.save(payment);

        reservationService.updateReservationStatusDirect(reservation.id(), ReservationStatus.CONFIRMED);

        eventPublisher.publishEvent(new AppointmentDomainEvent(
                reservation.id(),
                reservation.patientId(),
                reservation.doctorId(),
                reservation.clinicId(),
                NotificationType.APPOINTMENT_CONFIRMED,
                "Payment completed. Your appointment has been confirmed."
        ));

        return buildResponse(savedPayment);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentResponse> getMyPayments(UUID patientId, Pageable pageable) {
        Page<Payment> payments = paymentRepository.findByPatientIdOrderByCreatedAtDesc(patientId, pageable);
        return payments.map(this::buildResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentForReservation(UUID currentUserId, UUID reservationId) {
        ReservationResponse reservation = reservationService.getReservationDirect(reservationId);

        boolean isPatient = reservation.patientId().equals(currentUserId);
        boolean isDoctor = reservation.doctorId().equals(currentUserId);
        if (!isPatient && !isDoctor) {
            throw new EntityNotFoundException();
        }

        Payment payment = paymentRepository.findByReservationId(reservationId)
                .orElseThrow(EntityNotFoundException::new);

        return buildResponse(payment);
    }

    @Override
    @Transactional
    public PaymentResponse refundPayment(UUID adminOrSystemId, UUID paymentId, RefundRequest request) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(EntityNotFoundException::new);

        if (payment.getPaymentStatus() != PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Only completed payments can be refunded.");
        }

        String reason = (request != null && request.reason() != null) ? request.reason() : "Refund processed by admin";

        PaymentGatewayRefundRequest refundRequest = new PaymentGatewayRefundRequest(
                payment.getId(),
                payment.getTransactionReference(),
                payment.getAmount(),
                reason
        );

        PaymentGatewayRefundResponse refundResponse = paymentGateway.refund(refundRequest);
        if (!refundResponse.success()) {
            throw new IllegalStateException("Payment refund failed: " + refundResponse.errorMessage());
        }

        payment.setPaymentStatus(refundResponse.status() != null ? refundResponse.status() : PaymentStatus.REFUNDED);
        payment.setRefundReason(reason);

        Payment saved = paymentRepository.save(payment);
        return buildResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentResponse> listAllPayments(Pageable pageable) {
        Page<Payment> payments = paymentRepository.findAllByOrderByCreatedAtDesc(pageable);
        return payments.map(this::buildResponse);
    }

    private PaymentResponse buildResponse(Payment payment) {
        UserSummaryResponse patient = userDirectoryService.getUserSummary(payment.getPatientId()).orElse(null);
        String patientName = (patient != null) ? patient.name() : null;

        return new PaymentResponse(
                payment.getId(),
                payment.getReservationId(),
                payment.getPatientId(),
                patientName,
                payment.getAmount(),
                payment.getCurrency(),
                payment.getPaymentMethod(),
                payment.getPaymentStatus(),
                payment.getTransactionReference(),
                payment.getRefundReason(),
                payment.getCreatedAt(),
                payment.getUpdatedAt()
        );
    }
}
