package com.elevate.health_care.features.payment.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.notification.event.AppointmentDomainEvent;
import com.elevate.health_care.features.payment.dto.CheckoutRequest;
import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.dto.RefundRequest;
import com.elevate.health_care.features.payment.entity.Payment;
import com.elevate.health_care.features.payment.entity.PaymentStatus;
import com.elevate.health_care.features.payment.mapper.PaymentMapper;
import com.elevate.health_care.features.payment.repository.PaymentRepository;
import com.elevate.health_care.features.reservation.entity.Reservation;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.repository.ReservationRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final ReservationRepository reservationRepository;
    private final AuthRepository authRepository;
    private final PaymentMapper paymentMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public PaymentResponse checkout(UUID patientId, CheckoutRequest request) {
        Reservation reservation = reservationRepository.findById(request.reservationId())
                .orElseThrow(EntityNotFoundException::new);

        if (!reservation.getPatientId().equals(patientId)) {
            throw new EntityNotFoundException();
        }

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot pay for a cancelled reservation.");
        }

        Optional<Payment> existingOpt = paymentRepository.findByReservationId(reservation.getId());
        if (existingOpt.isPresent() && existingOpt.get().getPaymentStatus() == PaymentStatus.COMPLETED) {
            throw new IllegalStateException("Payment for this reservation is already completed.");
        }

        Payment payment = existingOpt.orElseGet(Payment::new);
        payment.setReservationId(reservation.getId());
        payment.setPatientId(patientId);
        payment.setAmount(reservation.getPrice());
        payment.setCurrency("EGP");
        payment.setPaymentMethod(request.paymentMethod());
        payment.setPaymentStatus(PaymentStatus.COMPLETED);
        if (payment.getTransactionReference() == null) {
            payment.setTransactionReference("txn_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        }

        Payment savedPayment = paymentRepository.save(payment);

        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservationRepository.save(reservation);

        eventPublisher.publishEvent(new AppointmentDomainEvent(
                reservation.getId(),
                reservation.getPatientId(),
                reservation.getDoctorId(),
                reservation.getClinicId(),
                com.elevate.health_care.features.notification.entity.NotificationType.APPOINTMENT_CONFIRMED,
                "Payment completed. Your appointment has been confirmed."
        ));

        return buildResponse(savedPayment);
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<PaymentResponse> getMyPayments(
            UUID patientId, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<Payment> payments =
                paymentRepository.findByPatientIdOrderByCreatedAtDesc(patientId, pageable);
        return payments.map(this::buildResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentForReservation(UUID currentUserId, UUID reservationId) {
        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(EntityNotFoundException::new);

        boolean isPatient = reservation.getPatientId().equals(currentUserId);
        boolean isDoctor = reservation.getDoctorId().equals(currentUserId);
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

        payment.setPaymentStatus(PaymentStatus.REFUNDED);
        payment.setRefundReason(request != null ? request.reason() : "Refund processed by admin");

        Payment saved = paymentRepository.save(payment);
        return buildResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<PaymentResponse> listAllPayments(
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<Payment> payments =
                paymentRepository.findAllByOrderByCreatedAtDesc(pageable);
        return payments.map(this::buildResponse);
    }

    private PaymentResponse buildResponse(Payment payment) {
        AppUser patient = authRepository.findById(payment.getPatientId()).orElse(null);
        String patientName = (patient != null) ? patient.getName() : null;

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
