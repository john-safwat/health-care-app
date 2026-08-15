package com.elevate.health_care.features.availability.mapper;

import com.elevate.health_care.features.availability.dto.CreateScheduleOverrideRequest;
import com.elevate.health_care.features.availability.dto.CreateScheduleRequest;
import com.elevate.health_care.features.availability.dto.ScheduleOverrideResponse;
import com.elevate.health_care.features.availability.dto.ScheduleResponse;
import com.elevate.health_care.features.availability.entity.DoctorSchedule;
import com.elevate.health_care.features.availability.entity.DoctorScheduleOverride;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ScheduleMapper {

    @Mapping(source = "active", target = "isActive")
    ScheduleResponse toResponse(DoctorSchedule schedule);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "doctorId", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    DoctorSchedule toEntity(CreateScheduleRequest request);

    @Mapping(source = "unavailable", target = "isUnavailable")
    ScheduleOverrideResponse toResponse(DoctorScheduleOverride override);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "doctorId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(source = "isUnavailable", target = "unavailable")
    DoctorScheduleOverride toEntity(CreateScheduleOverrideRequest request);
}
