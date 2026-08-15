package com.elevate.health_care.features.availability.repository;

import com.elevate.health_care.features.availability.entity.DoctorSchedule;
import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, UUID> {

    List<DoctorSchedule> findByDoctorId(UUID doctorId);

    List<DoctorSchedule> findByDoctorIdAndIsActiveTrue(UUID doctorId);

    List<DoctorSchedule> findByDoctorIdAndDayOfWeekAndIsActiveTrue(UUID doctorId, DayOfWeek dayOfWeek);

    List<DoctorSchedule> findByDoctorIdAndClinicIdAndDayOfWeekAndIsActiveTrue(
            UUID doctorId, UUID clinicId, DayOfWeek dayOfWeek);
}
