package com.elevate.health_care.features.doctor.repository;

import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for {@link DoctorProfile}. No custom query methods yet.
 */
@Repository
public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, UUID> {
}