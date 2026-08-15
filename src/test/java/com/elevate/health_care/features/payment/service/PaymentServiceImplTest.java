package com.elevate.health_care.features.payment.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.payment.config.PaymentProperties;
import com.elevate.health_care.features.payment.dto.CheckoutRequest;
import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.dto.RefundRequest;
import com.elevate.health_care.features.payment.entity.Payment;
import com.elevate.health_care.features.payment.entity.PaymentMethod;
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
import com.elevate.health_care.features.reservation.entity.ReservationType;
import com.elevate.health_care.features.reservation.service.ReservationService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private ReservationService reservationService;
    @Mock
    private UserDirectoryService userDirectoryService;
    @Mock
    private PaymentGateway paymentGateway;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PaymentProperties paymentProperties;
    private PaymentMapper paymentMapper;
    private PaymentServiceImpl paymentService;

    @BeforeEach
    void setUp() {
        paymentProperties = new PaymentProperties();
        paymentProperties.setDefaultCurrency("EGP");
        paymentMapper = Mappers.getMapper(PaymentMapper.class);
        paymentService = new PaymentServiceImpl(
                paymentRepository,
                reservationService,
                userDirectoryService,
                paymentGateway,
                paymentProperties,
                paymentMapper,
                eventPublisher
        );
    }

    @Test
    void checkout_successfulPayment_confirmsReservation() {
        UUID patientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse reservation = new ReservationResponse(
                reservationId,
                patientId,
                "Patient Name",
                "+201000000000",
                null,
                null,
                UUID.randomUUID(),
                "Doctor Name",
                null,
                null,
                ReservationType.IN_PERSON,
                ReservationStatus.PENDING_CONFIRMATION,
                LocalDate.now(),
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                BigDecimal.valueOf(350),
                null,
                null,
                null,
                Instant.now(),
                Instant.now()
        );

        UserSummaryResponse patientUser = new UserSummaryResponse(
                patientId, "Patient Name", "patient@example.com", "+201000000000", "PATIENT", Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);
        when(paymentRepository.findByReservationId(reservationId)).thenReturn(Optional.empty());
        when(paymentGateway.charge(any(PaymentGatewayChargeRequest.class)))
                .thenReturn(new PaymentGatewayChargeResponse(true, "txn_1234567890abcdef", PaymentStatus.COMPLETED, null));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(i -> {
            Payment p = i.getArgument(0);
            p.setId(UUID.randomUUID());
            return p;
        });
        when(userDirectoryService.getUserSummary(patientId)).thenReturn(Optional.of(patientUser));

        CheckoutRequest request = new CheckoutRequest(reservationId, PaymentMethod.CREDIT_CARD);
        PaymentResponse response = paymentService.checkout(patientId, request);

        assertNotNull(response.id());
        assertEquals(PaymentStatus.COMPLETED, response.paymentStatus());
        assertEquals(BigDecimal.valueOf(350), response.amount());
        assertEquals("EGP", response.currency());
        assertEquals("txn_1234567890abcdef", response.transactionReference());
        verify(reservationService).updateReservationStatusDirect(reservationId, ReservationStatus.CONFIRMED);
    }

    @Test
    void checkout_cancelledReservation_throwsIllegalStateException() {
        UUID patientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse reservation = new ReservationResponse(
                reservationId,
                patientId,
                "Patient Name",
                "+201000000000",
                null,
                null,
                UUID.randomUUID(),
                "Doctor Name",
                null,
                null,
                ReservationType.IN_PERSON,
                ReservationStatus.CANCELLED,
                LocalDate.now(),
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                BigDecimal.valueOf(350),
                null,
                null,
                null,
                Instant.now(),
                Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);

        CheckoutRequest request = new CheckoutRequest(reservationId, PaymentMethod.CREDIT_CARD);
        assertThrows(IllegalStateException.class, () -> paymentService.checkout(patientId, request));
    }

    @Test
    void checkout_unauthorizedPatient_throwsEntityNotFoundException() {
        UUID patientId = UUID.randomUUID();
        UUID otherPatientId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        ReservationResponse reservation = new ReservationResponse(
                reservationId,
                patientId,
                "Patient Name",
                "+201000000000",
                null,
                null,
                UUID.randomUUID(),
                "Doctor Name",
                null,
                null,
                ReservationType.IN_PERSON,
                ReservationStatus.PENDING_CONFIRMATION,
                LocalDate.now(),
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                BigDecimal.valueOf(350),
                null,
                null,
                null,
                Instant.now(),
                Instant.now()
        );

        when(reservationService.getReservationDirect(reservationId)).thenReturn(reservation);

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
        payment.setTransactionReference("txn_1234567890abcdef");
        payment.setPatientId(UUID.randomUUID());

        when(paymentRepository.findById(paymentId)).thenReturn(Optional.of(payment));
        when(paymentGateway.refund(any(PaymentGatewayRefundRequest.class)))
                .thenReturn(new PaymentGatewayRefundResponse(true, PaymentStatus.REFUNDED, null));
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

        Pageable pageable = PageRequest.of(0, 10);
        when(paymentRepository.findByPatientIdOrderByCreatedAtDesc(patientId, pageable))
                .thenReturn(new PageImpl<>(List.of(p), pageable, 1));

        Page<PaymentResponse> list = paymentService.getMyPayments(patientId, pageable);
        assertEquals(1, list.getContent().size());
        assertEquals(BigDecimal.valueOf(200), list.getContent().get(0).amount());
    }
}
