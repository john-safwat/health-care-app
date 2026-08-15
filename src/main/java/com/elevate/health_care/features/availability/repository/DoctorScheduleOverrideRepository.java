package com.elevate.health_care.features.availability.repository;

import com.elevate.health_care.features.availability.entity.DoctorScheduleOverride;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DoctorScheduleOverrideRepository extends JpaRepository<DoctorScheduleOverride, UUID> {

    List<DoctorScheduleOverride> findByDoctorId(UUID doctorId);

    List<DoctorScheduleOverride> findByDoctorIdAndOverrideDate(UUID doctorId, LocalDate overrideDate);

    List<DoctorScheduleOverride> findByDoctorIdAndClinicIdAndOverrideDate(
            UUID doctorId, UUID clinicId, LocalDate overrideDate);
}
