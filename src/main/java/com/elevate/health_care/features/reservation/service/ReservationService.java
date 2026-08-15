package com.elevate.health_care.features.reservation.service;

import com.elevate.health_care.features.reservation.dto.CancelReservationRequest;
import com.elevate.health_care.features.reservation.dto.CreateReservationRequest;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.dto.UpdateReservationStatusRequest;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReservationService {

    ReservationResponse bookReservation(UUID patientId, CreateReservationRequest request);

    ReservationResponse getReservationById(UUID currentUserId, UUID reservationId);

    Page<ReservationResponse> listPatientReservations(UUID patientId, ReservationStatus status, Pageable pageable);

    Page<ReservationResponse> listDoctorReservations(UUID doctorId, LocalDate date, ReservationStatus status, Pageable pageable);

    Page<ReservationResponse> listClinicReservations(UUID clinicAdminId, LocalDate date, ReservationStatus status, Pageable pageable);

    ReservationResponse cancelReservation(UUID currentUserId, UUID reservationId, CancelReservationRequest request);

    ReservationResponse updateReservationStatus(UUID doctorOrAdminId, UUID reservationId, UpdateReservationStatusRequest request);

    ReservationResponse getReservationDirect(UUID reservationId);

    void updateReservationStatusDirect(UUID reservationId, ReservationStatus newStatus);

    long countReservations();

    long countReservationsByStatus(ReservationStatus status);

    java.math.BigDecimal sumCompletedRevenue();

    java.util.List<java.time.LocalTime> findActiveSlotStartTimes(UUID doctorId, LocalDate date);
}
