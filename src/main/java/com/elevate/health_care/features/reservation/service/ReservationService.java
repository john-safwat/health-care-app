package com.elevate.health_care.features.reservation.service;

import com.elevate.health_care.features.reservation.dto.CancelReservationRequest;
import com.elevate.health_care.features.reservation.dto.CreateReservationRequest;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.dto.UpdateReservationStatusRequest;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ReservationService {

    ReservationResponse bookReservation(UUID patientId, CreateReservationRequest request);

    ReservationResponse getReservationById(UUID currentUserId, UUID reservationId);

    List<ReservationResponse> listPatientReservations(UUID patientId, ReservationStatus status);

    List<ReservationResponse> listDoctorReservations(UUID doctorId, LocalDate date, ReservationStatus status);

    List<ReservationResponse> listClinicReservations(UUID clinicAdminId, LocalDate date, ReservationStatus status);

    ReservationResponse cancelReservation(UUID currentUserId, UUID reservationId, CancelReservationRequest request);

    ReservationResponse updateReservationStatus(UUID doctorOrAdminId, UUID reservationId, UpdateReservationStatusRequest request);
}
