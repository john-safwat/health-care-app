package com.elevate.health_care.features.payment.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.service.PaymentService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Reservation payment lookup endpoints for appointment participants.
 * Gated to authenticated users. Mapped at {@code /v1/payments}.
 */
@RestController
@RequestMapping("/v1/payments")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/reservation/{reservationId}")
    public ResponseEntity<BaseResponseBody<PaymentResponse>> getPaymentForReservation(
            @AuthenticationPrincipal AppUser principal,
            @PathVariable UUID reservationId) {
        PaymentResponse response = paymentService.getPaymentForReservation(principal.getId(), reservationId);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }
}
