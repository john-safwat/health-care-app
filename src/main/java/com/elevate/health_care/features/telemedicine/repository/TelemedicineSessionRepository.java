package com.elevate.health_care.features.telemedicine.repository;

import com.elevate.health_care.features.telemedicine.entity.TelemedicineSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TelemedicineSessionRepository extends JpaRepository<TelemedicineSession, UUID> {

    Optional<TelemedicineSession> findByReservationId(UUID reservationId);

    Page<TelemedicineSession> findByDoctorIdOrderByCreatedAtDesc(UUID doctorId, Pageable pageable);

    Page<TelemedicineSession> findByPatientIdOrderByCreatedAtDesc(UUID patientId, Pageable pageable);

    List<TelemedicineSession> findByDoctorIdOrderByCreatedAtDesc(UUID doctorId);

    List<TelemedicineSession> findByPatientIdOrderByCreatedAtDesc(UUID patientId);
}
