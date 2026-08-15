package com.elevate.health_care.features.review.repository;

import com.elevate.health_care.features.review.entity.Review;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {

    List<Review> findByDoctorIdOrderByCreatedAtDesc(UUID doctorId);

    List<Review> findByClinicIdOrderByCreatedAtDesc(UUID clinicId);

    List<Review> findByPatientIdOrderByCreatedAtDesc(UUID patientId);

    boolean existsByReservationId(UUID reservationId);

    long countByDoctorId(UUID doctorId);

    long countByClinicId(UUID clinicId);
}
