package com.elevate.health_care.features.reservation.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.dto.UpdateReservationStatusRequest;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.service.ReservationService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Clinic admin appointment management endpoints for their assigned clinic.
 * Gated to {@code CLINIC_ADMIN} role. Mapped at {@code /v1/clinic-admins/me/clinic/reservations}.
 */
@RestController
@RequestMapping("/v1/clinic-admins/me/clinic/reservations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CLINIC_ADMIN')")
public class ClinicReservationController {

    private final ReservationService reservationService;

    @GetMapping
    public ResponseEntity<BaseResponseBody<org.springframework.data.domain.Page<ReservationResponse>>> listClinicReservations(
            @AuthenticationPrincipal AppUser user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) ReservationStatus status,
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<ReservationResponse> response =
                reservationService.listClinicReservations(user.getId(), date, status, pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<BaseResponseBody<ReservationResponse>> updateStatus(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateReservationStatusRequest request) {
        ReservationResponse response = reservationService.updateReservationStatus(user.getId(), id, request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Reservation status updated", HttpStatus.OK));
    }
}
