package com.elevate.health_care.features.availability.service;

import com.elevate.health_care.features.availability.dto.CreateScheduleOverrideRequest;
import com.elevate.health_care.features.availability.dto.CreateScheduleRequest;
import com.elevate.health_care.features.availability.dto.ScheduleOverrideResponse;
import com.elevate.health_care.features.availability.dto.ScheduleResponse;
import java.util.List;
import java.util.UUID;

public interface DoctorScheduleService {

    ScheduleResponse createSchedule(UUID doctorId, CreateScheduleRequest request);

    List<ScheduleResponse> listDoctorSchedules(UUID doctorId);

    void deleteSchedule(UUID doctorId, UUID scheduleId);

    ScheduleOverrideResponse createOverride(UUID doctorId, CreateScheduleOverrideRequest request);

    List<ScheduleOverrideResponse> listDoctorOverrides(UUID doctorId);

    void deleteOverride(UUID doctorId, UUID overrideId);
}
