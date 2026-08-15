package com.elevate.health_care.features.clinic.mapper;

import com.elevate.health_care.features.clinic.dto.AddressDto;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.dto.CreateClinicRequest;
import com.elevate.health_care.features.clinic.dto.WorkingHoursDto;
import com.elevate.health_care.features.clinic.entity.Address;
import com.elevate.health_care.features.clinic.entity.Clinic;
import com.elevate.health_care.features.clinic.entity.WorkingHours;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface ClinicMapper {

    ClinicResponse toResponse(Clinic clinic);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "ratingAvg", ignore = true)
    @Mapping(target = "approvalStatus", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    Clinic toEntity(CreateClinicRequest request);

    Address toEntity(AddressDto dto);

    AddressDto toDto(Address address);

    WorkingHours toEntity(WorkingHoursDto dto);

    WorkingHoursDto toDto(WorkingHours workingHours);
}
