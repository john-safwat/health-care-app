package com.elevate.health_care.features.payment.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.dto.RefundRequest;
import com.elevate.health_care.features.payment.service.PaymentService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Platform admin payment ledger and refund processing endpoints.
 * Gated to {@code ADMIN} role. Mapped at {@code /v1/admins/payments}.
 */
@RestController
@RequestMapping("/v1/admins/payments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminPaymentController {

    private final PaymentService paymentService;

    @GetMapping
    public ResponseEntity<BaseResponseBody<org.springframework.data.domain.Page<PaymentResponse>>> listAllPayments(
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<PaymentResponse> response = paymentService.listAllPayments(pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PostMapping("/{id}/refund")
    public ResponseEntity<BaseResponseBody<PaymentResponse>> refundPayment(
            @AuthenticationPrincipal AppUser principal,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) RefundRequest request) {
        PaymentResponse response = paymentService.refundPayment(principal.getId(), id, request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Payment refunded successfully", HttpStatus.OK));
    }
}
