package com.elevate.health_care.features.payment.repository;

import com.elevate.health_care.features.payment.entity.Payment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    Optional<Payment> findByReservationId(UUID reservationId);

    Page<Payment> findByPatientIdOrderByCreatedAtDesc(UUID patientId, Pageable pageable);

    Page<Payment> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Payment> findByPatientIdOrderByCreatedAtDesc(UUID patientId);

    List<Payment> findAllByOrderByCreatedAtDesc();
}
