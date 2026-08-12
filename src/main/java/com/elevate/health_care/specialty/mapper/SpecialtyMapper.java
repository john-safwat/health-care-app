package com.elevate.health_care.specialty.mapper;

import com.elevate.health_care.specialty.dto.request.SpecialtyRequest;
import com.elevate.health_care.specialty.dto.response.SpecialtyResponse;
import com.elevate.health_care.specialty.entity.Specialty;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface SpecialtyMapper {

    SpecialtyResponse toResponse(Specialty specialty);

    /**
     * Maps a create request onto a new entity. {@code id} and the audit columns
     * (populated by {@code AuditingEntityListener} / the {@code UUID} generator,
     * never from the request) are ignored.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    Specialty toEntity(SpecialtyRequest request);

    /**
     * Applies a rename request onto an existing entity, keeping its id and audit
     * trail intact.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    void applyUpdate(@MappingTarget Specialty specialty, SpecialtyRequest request);
}
