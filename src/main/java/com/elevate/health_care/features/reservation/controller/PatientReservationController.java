package com.elevate.health_care.features.reservation.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.reservation.dto.CancelReservationRequest;
import com.elevate.health_care.features.reservation.dto.CreateReservationRequest;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.service.ReservationService;
import jakarta.validation.Valid;
import java.net.URI;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Patient self-service reservation booking and appointment history.
 * Gated to {@code PATIENT} role. Mapped at {@code /v1/patients/me/reservations}.
 */
@RestController
@RequestMapping("/v1/patients/me/reservations")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
public class PatientReservationController {

    private final ReservationService reservationService;

    @PostMapping
    public ResponseEntity<BaseResponseBody<ReservationResponse>> bookReservation(
            @AuthenticationPrincipal AppUser user,
            @Valid @RequestBody CreateReservationRequest request) {
        ReservationResponse response = reservationService.bookReservation(user.getId(), request);
        return ResponseEntity
                .created(URI.create("/api/v1/patients/me/reservations/" + response.id()))
                .body(BaseResponseBody.success(response, "Reservation booked successfully", HttpStatus.CREATED));
    }

    @GetMapping
    public ResponseEntity<BaseResponseBody<org.springframework.data.domain.Page<ReservationResponse>>> listMyReservations(
            @AuthenticationPrincipal AppUser user,
            @RequestParam(required = false) ReservationStatus status,
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<ReservationResponse> response =
                reservationService.listPatientReservations(user.getId(), status, pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BaseResponseBody<ReservationResponse>> getMyReservation(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id) {
        ReservationResponse response = reservationService.getReservationById(user.getId(), id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<BaseResponseBody<ReservationResponse>> cancelReservation(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id,
            @RequestBody(required = false) CancelReservationRequest request) {
        ReservationResponse response = reservationService.cancelReservation(user.getId(), id, request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Reservation cancelled", HttpStatus.OK));
    }
}
