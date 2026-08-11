package com.elevate.health_care.patient.mapper;

import com.elevate.health_care.patient.dto.response.PatientResponse;
import com.elevate.health_care.patient.entity.Patient;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PatientMapper {

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "name", source = "user.name")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "phone", source = "user.phone")
    PatientResponse toResponse(Patient patient);
}
