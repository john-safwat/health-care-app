package com.elevate.health_care.features.availability.service;

import com.elevate.health_care.features.availability.dto.AvailableSlotDto;
import com.elevate.health_care.features.availability.entity.DoctorSchedule;
import com.elevate.health_care.features.availability.entity.DoctorScheduleOverride;
import com.elevate.health_care.features.availability.repository.DoctorScheduleOverrideRepository;
import com.elevate.health_care.features.availability.repository.DoctorScheduleRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AvailabilityServiceImpl implements AvailabilityService {

    private final DoctorScheduleRepository doctorScheduleRepository;
    private final DoctorScheduleOverrideRepository doctorScheduleOverrideRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AvailableSlotDto> getAvailableSlots(UUID doctorId, UUID clinicId, LocalDate date) {
        if (date == null) {
            date = LocalDate.now();
        }

        // 1. Check overrides
        List<DoctorScheduleOverride> overrides = (clinicId != null)
                ? doctorScheduleOverrideRepository.findByDoctorIdAndClinicIdAndOverrideDate(doctorId, clinicId, date)
                : doctorScheduleOverrideRepository.findByDoctorIdAndOverrideDate(doctorId, date);

        boolean isOff = overrides.stream().anyMatch(DoctorScheduleOverride::isUnavailable);
        if (isOff) {
            return Collections.emptyList();
        }

        // 2. Custom time window from override (if present)
        DoctorScheduleOverride customHoursOverride = overrides.stream()
                .filter(o -> o.getCustomStartTime() != null && o.getCustomEndTime() != null)
                .findFirst()
                .orElse(null);

        List<AvailableSlotDto> slots = new ArrayList<>();

        if (customHoursOverride != null) {
            sliceIntoSlots(
                    slots,
                    date,
                    doctorId,
                    clinicId != null ? clinicId : customHoursOverride.getClinicId(),
                    customHoursOverride.getCustomStartTime(),
                    customHoursOverride.getCustomEndTime(),
                    30
            );
            return slots;
        }

        // 3. Recurring weekly schedules
        DayOfWeek dayOfWeek = date.getDayOfWeek();
        List<DoctorSchedule> schedules = (clinicId != null)
                ? doctorScheduleRepository.findByDoctorIdAndClinicIdAndDayOfWeekAndIsActiveTrue(doctorId, clinicId, dayOfWeek)
                : doctorScheduleRepository.findByDoctorIdAndDayOfWeekAndIsActiveTrue(doctorId, dayOfWeek);

        for (DoctorSchedule schedule : schedules) {
            sliceIntoSlots(
                    slots,
                    date,
                    doctorId,
                    schedule.getClinicId(),
                    schedule.getStartTime(),
                    schedule.getEndTime(),
                    schedule.getSlotDurationMinutes() > 0 ? schedule.getSlotDurationMinutes() : 30
            );
        }

        return slots;
    }

    private void sliceIntoSlots(
            List<AvailableSlotDto> slots,
            LocalDate date,
            UUID doctorId,
            UUID clinicId,
            LocalTime start,
            LocalTime end,
            int durationMinutes
    ) {
        LocalTime current = start;
        while (!current.plusMinutes(durationMinutes).isAfter(end)) {
            LocalTime next = current.plusMinutes(durationMinutes);
            slots.add(new AvailableSlotDto(date, current, next, doctorId, clinicId));
            current = next;
        }
    }
}
