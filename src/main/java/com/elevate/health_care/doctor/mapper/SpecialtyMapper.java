package com.elevate.health_care.doctor.mapper;

import com.elevate.health_care.doctor.dto.response.SpecialtyResponse;
import com.elevate.health_care.doctor.entity.Specialty;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface SpecialtyMapper {

    SpecialtyResponse toResponse(Specialty specialty);
}
