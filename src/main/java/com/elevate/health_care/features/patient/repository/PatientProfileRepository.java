package com.elevate.health_care.features.patient.repository;

import com.elevate.health_care.features.patient.entity.PatientProfile;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for {@link PatientProfile}. No custom query methods yet —
 * registration saves by the {@code @MapsId}-shared id; lookups will be added as the patient
 * feature grows (CLAUDE.md §5.4).
 */
@Repository
public interface PatientProfileRepository extends JpaRepository<PatientProfile, UUID> {
}