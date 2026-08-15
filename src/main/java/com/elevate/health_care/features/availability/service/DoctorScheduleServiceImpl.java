package com.elevate.health_care.features.availability.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.availability.dto.CreateScheduleOverrideRequest;
import com.elevate.health_care.features.availability.dto.CreateScheduleRequest;
import com.elevate.health_care.features.availability.dto.ScheduleOverrideResponse;
import com.elevate.health_care.features.availability.dto.ScheduleResponse;
import com.elevate.health_care.features.availability.entity.DoctorSchedule;
import com.elevate.health_care.features.availability.entity.DoctorScheduleOverride;
import com.elevate.health_care.features.availability.mapper.ScheduleMapper;
import com.elevate.health_care.features.availability.repository.DoctorScheduleOverrideRepository;
import com.elevate.health_care.features.availability.repository.DoctorScheduleRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DoctorScheduleServiceImpl implements DoctorScheduleService {

    private final DoctorScheduleRepository doctorScheduleRepository;
    private final DoctorScheduleOverrideRepository doctorScheduleOverrideRepository;
    private final ScheduleMapper scheduleMapper;

    @Override
    @Transactional
    public ScheduleResponse createSchedule(UUID doctorId, CreateScheduleRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw new IllegalArgumentException("Schedule endTime must be strictly after startTime");
        }

        DoctorSchedule schedule = scheduleMapper.toEntity(request);
        schedule.setDoctorId(doctorId);
        if (request.slotDurationMinutes() != null) {
            schedule.setSlotDurationMinutes(request.slotDurationMinutes());
        } else {
            schedule.setSlotDurationMinutes(30);
        }
        schedule.setActive(true);

        DoctorSchedule saved = doctorScheduleRepository.save(schedule);
        return scheduleMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScheduleResponse> listDoctorSchedules(UUID doctorId) {
        List<DoctorSchedule> schedules = doctorScheduleRepository.findByDoctorId(doctorId);
        return schedules.stream()
                .map(scheduleMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void deleteSchedule(UUID doctorId, UUID scheduleId) {
        DoctorSchedule schedule = doctorScheduleRepository.findById(scheduleId)
                .orElseThrow(EntityNotFoundException::new);

        if (!schedule.getDoctorId().equals(doctorId)) {
            throw new EntityNotFoundException();
        }

        doctorScheduleRepository.delete(schedule);
    }

    @Override
    @Transactional
    public ScheduleOverrideResponse createOverride(UUID doctorId, CreateScheduleOverrideRequest request) {
        if (!request.isUnavailable() && request.customStartTime() != null && request.customEndTime() != null) {
            if (!request.customEndTime().isAfter(request.customStartTime())) {
                throw new IllegalArgumentException("customEndTime must be after customStartTime");
            }
        }

        DoctorScheduleOverride override = scheduleMapper.toEntity(request);
        override.setDoctorId(doctorId);

        DoctorScheduleOverride saved = doctorScheduleOverrideRepository.save(override);
        return scheduleMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ScheduleOverrideResponse> listDoctorOverrides(UUID doctorId) {
        List<DoctorScheduleOverride> overrides = doctorScheduleOverrideRepository.findByDoctorId(doctorId);
        return overrides.stream()
                .map(scheduleMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void deleteOverride(UUID doctorId, UUID overrideId) {
        DoctorScheduleOverride override = doctorScheduleOverrideRepository.findById(overrideId)
                .orElseThrow(EntityNotFoundException::new);

        if (!override.getDoctorId().equals(doctorId)) {
            throw new EntityNotFoundException();
        }

        doctorScheduleOverrideRepository.delete(override);
    }
}
