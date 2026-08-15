package com.elevate.health_care.features.reservation.repository;

import com.elevate.health_care.features.reservation.entity.Reservation;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    List<Reservation> findByPatientIdOrderByAppointmentDateDescStartTimeDesc(UUID patientId);

    List<Reservation> findByPatientIdAndStatusOrderByAppointmentDateDescStartTimeDesc(
            UUID patientId, ReservationStatus status);

    List<Reservation> findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(UUID doctorId, LocalDate appointmentDate);

    List<Reservation> findByDoctorIdAndAppointmentDateAndStatusIn(
            UUID doctorId, LocalDate appointmentDate, Collection<ReservationStatus> statuses);

    List<Reservation> findByDoctorIdAndStatus(UUID doctorId, ReservationStatus status);

    List<Reservation> findByClinicIdAndAppointmentDateOrderByStartTimeAsc(UUID clinicId, LocalDate appointmentDate);

    List<Reservation> findByClinicIdAndAppointmentDateAndStatus(
            UUID clinicId, LocalDate appointmentDate, ReservationStatus status);

    boolean existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusIn(
            UUID doctorId, LocalDate appointmentDate, LocalTime startTime, Collection<ReservationStatus> statuses);
}
