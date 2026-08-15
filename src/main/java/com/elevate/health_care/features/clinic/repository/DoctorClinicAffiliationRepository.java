package com.elevate.health_care.features.clinic.repository;

import com.elevate.health_care.features.clinic.entity.AffiliationStatus;
import com.elevate.health_care.features.clinic.entity.DoctorClinicAffiliation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DoctorClinicAffiliationRepository extends JpaRepository<DoctorClinicAffiliation, UUID> {

    Optional<DoctorClinicAffiliation> findByDoctorIdAndClinicId(UUID doctorId, UUID clinicId);

    List<DoctorClinicAffiliation> findByClinicId(UUID clinicId);

    List<DoctorClinicAffiliation> findByClinicIdAndStatus(UUID clinicId, AffiliationStatus status);

    List<DoctorClinicAffiliation> findByDoctorId(UUID doctorId);

    List<DoctorClinicAffiliation> findByDoctorIdAndStatus(UUID doctorId, AffiliationStatus status);
}
