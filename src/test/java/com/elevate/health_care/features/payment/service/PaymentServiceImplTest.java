package com.elevate.health_care.features.payment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.payment.dto.CheckoutRequest;
import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.dto.RefundRequest;
import com.elevate.health_care.features.payment.entity.Payment;
import com.elevate.health_care.features.payment.entity.PaymentMethod;
import com.elevate.health_care.features.payment.entity.PaymentStatus;
import com.elevate.health_care.features.payment.mapper.PaymentMapper;
import com.elevate.health_care.features.payment.repository.PaymentRepository;
import com.elevate.health_care.features.reservation.entity.Reservation;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.repository.ReservationRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private AuthRepository authRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PaymentMapper paymentMapper;
    private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {
        paymentMapper = Mappers.getMapper(PaymentMapper.class);
        paymentService = new PaymentServiceImpl(
                paymentRepository,
                reservationRepository,
                authRepository,
                paymentMapper,
                eventPublisher
        );
    }

    @Test
    void checkout_successfulPayment_confirmsReservation() {
        UUID patientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setPatientId(patientId);
        reservation.setDoctorId(UUID.randomUUID());
        reservation.setPrice(BigDecimal.valueOf(350));
        reservation.setStatus(ReservationStatus.PENDING_CONFIRMATION);

        AppUser patientUser = new AppUser();
        patientUser.setId(patientId);
        patientUser.setName("Patient Name");

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));
        when(paymentRepository.findByReservationId(reservationId)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> {
            Payment p = i.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });
        when(authRepository.findById(patientId)).thenReturn(Optional.of(patientUser));

        CheckoutRequest request = new CheckoutRequest(reservationId, PaymentMethod.CREDIT_CARD);
        PaymentResponse response = paymentService.checkout(patientId, request);

        assertNotNull(response.id());
        assertEquals(PaymentStatus.COMPLETED, response.paymentStatus());
        assertEquals(BigDecimal.valueOf(350), response.amount());
        assertEquals("EGP", response.currency());
        assertEquals(ReservationStatus.CONFIRMED, reservation.getStatus());
        verify(reservationRepository).save(reservation);
    }

    @Test
    void checkout_cancelledReservation_throwsIllegalStateException() {
        UUID patientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setPatientId(patientId);
        reservation.setStatus(ReservationStatus.CANCELLED);

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

        CheckoutRequest request = new CheckoutRequest(reservationId, PaymentMethod.CREDIT_CARD);
        assertThrows(IllegalStateException.class, () -> paymentService.checkout(patientId, request));
    }

    @Test
    void checkout_unauthorizedPatient_throwsEntityNotFoundException() {
        UUID patientId = UUID.randomUUID();
        UUID otherPatientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        Reservation reservation = new Reservation();
        reservation.setId(reservationId);
        reservation.setPatientId(patientId);

        when(reservationRepository.findById(reservationId)).thenReturn(Optional.of(reservation));

        CheckoutRequest request = new CheckoutRequest(reservationId, PaymentMethod.CREDIT_CARD);
        assertThrows(EntityNotFoundException.class, () -> paymentService.checkout(otherPatientId, request));
    }

    @Test
    void refundPayment_successfulRefund() {
        UUID paymentId = UUID.randomUUID();
        Payment payment = new Payment();
        payment.setId(paymentId);
        payment.setPaymentStatus(PaymentStatus.COMPLETED);
        payment.setAmount(BigDecimal.valueOf(400));
        payment.setPatientId(UUID.randomUUID());

        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        RefundRequest request = new RefundRequest("Doctor unavailable");
        PaymentResponse response = paymentService.refundPayment(UUID.randomUUID(), paymentId, request);

        assertEquals(PaymentStatus.REFUNDED, response.paymentStatus());
        assertEquals("Doctor unavailable", response.refundReason());
    }

    @Test
    void getMyPayments_returnsList() {
        UUID patientId = UUID.randomUUID();
        Payment p = new Payment();
        p.setId(UUID.randomUUID());
        p.setPatientId(patientId);
        p.setAmount(BigDecimal.valueOf(200));
        p.setPaymentStatus(PaymentStatus.COMPLETED);

        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(0, 10);
        when(paymentRepository.findByPatientIdOrderByCreatedAtDesc(patientId, pageable))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(p)));

        org.springframework.data.domain.Page<PaymentResponse> list = paymentService.getMyPayments(patientId, pageable);
        assertEquals(1, list.getContent().size());
        assertEquals(BigDecimal.valueOf(200), list.getContent().get(0).amount());
    }
}
