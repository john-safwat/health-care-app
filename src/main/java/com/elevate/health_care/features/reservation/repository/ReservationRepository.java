package com.elevate.health_care.features.reservation.repository;

import com.elevate.health_care.features.reservation.entity.Reservation;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

    Page<Reservation> findByPatientIdOrderByAppointmentDateDescStartTimeDesc(UUID patientId, Pageable pageable);

    Page<Reservation> findByPatientIdAndStatusOrderByAppointmentDateDescStartTimeDesc(
            UUID patientId, ReservationStatus status, Pageable pageable);

    Page<Reservation> findByDoctorIdOrderByAppointmentDateDescStartTimeDesc(UUID doctorId, Pageable pageable);

    Page<Reservation> findByDoctorIdAndStatusOrderByAppointmentDateDescStartTimeDesc(
            UUID doctorId, ReservationStatus status, Pageable pageable);

    Page<Reservation> findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(
            UUID doctorId, LocalDate appointmentDate, Pageable pageable);

    Page<Reservation> findByDoctorIdAndAppointmentDateAndStatusOrderByStartTimeAsc(
            UUID doctorId, LocalDate appointmentDate, ReservationStatus status, Pageable pageable);

    Page<Reservation> findByClinicIdOrderByAppointmentDateDescStartTimeDesc(UUID clinicId, Pageable pageable);

    Page<Reservation> findByClinicIdAndStatusOrderByAppointmentDateDescStartTimeDesc(
            UUID clinicId, ReservationStatus status, Pageable pageable);

    Page<Reservation> findByClinicIdAndAppointmentDateOrderByStartTimeAsc(
            UUID clinicId, LocalDate appointmentDate, Pageable pageable);

    Page<Reservation> findByClinicIdAndAppointmentDateAndStatusOrderByStartTimeAsc(
            UUID clinicId, LocalDate appointmentDate, ReservationStatus status, Pageable pageable);

    List<Reservation> findByDoctorIdAndAppointmentDateAndStatusIn(
            UUID doctorId, LocalDate appointmentDate, Collection<ReservationStatus> statuses);

    boolean existsByDoctorIdAndAppointmentDateAndStartTimeAndStatusIn(
            UUID doctorId, LocalDate appointmentDate, LocalTime startTime, Collection<ReservationStatus> statuses);

    long countByStatus(ReservationStatus status);

    @Query("SELECT COALESCE(SUM(r.price), 0) FROM Reservation r WHERE r.status = :status")
    BigDecimal sumPriceByStatus(@Param("status") ReservationStatus status);

    @Query("SELECT r.startTime FROM Reservation r WHERE r.doctorId = :doctorId AND r.appointmentDate = :appointmentDate AND r.status IN :statuses")
    List<LocalTime> findActiveSlotTimesByDoctorAndDate(
            @Param("doctorId") UUID doctorId,
            @Param("appointmentDate") LocalDate appointmentDate,
            @Param("statuses") Collection<ReservationStatus> statuses);
}
