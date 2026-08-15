package com.elevate.health_care.features.telemedicine.repository;

import com.elevate.health_care.features.telemedicine.entity.TelemedicineSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TelemedicineSessionRepository extends JpaRepository<TelemedicineSession, UUID> {

    Optional<TelemedicineSession> findByReservationId(UUID reservationId);

    List<TelemedicineSession> findByDoctorIdOrderByCreatedAtDesc(UUID doctorId);

    List<TelemedicineSession> findByPatientIdOrderByCreatedAtDesc(UUID patientId);
}
