package com.elevate.health_care.features.admin.mapper;

import com.elevate.health_care.features.admin.dto.ClinicAdminProfileResponse;
import com.elevate.health_care.features.admin.dto.ClinicAdminProfileUpdateRequest;
import com.elevate.health_care.features.admin.entity.ClinicAdminProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface ClinicAdminProfileMapper {

    @Mapping(target = "name", source = "user.name")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "phone", source = "user.phone")
    ClinicAdminProfileResponse toResponse(ClinicAdminProfile profile);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "clinicId", ignore = true)
    void applyUpdate(@MappingTarget ClinicAdminProfile profile, ClinicAdminProfileUpdateRequest request);
}
