package com.elevate.health_care.features.admin.mapper;

import com.elevate.health_care.features.admin.dto.AdminProfileResponse;
import com.elevate.health_care.features.admin.dto.AdminProfileUpdateRequest;
import com.elevate.health_care.features.admin.entity.AdminProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/** MapStruct {@code AdminProfile} Entity &lt;-&gt; DTO mapper (CLAUDE.md §6). */
@Mapper(componentModel = "spring")
public interface AdminProfileMapper {

    @Mapping(target = "name", source = "user.name")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "phone", source = "user.phone")
    AdminProfileResponse toResponse(AdminProfile profile);

    /** Mutates the update-eligible fields of {@code profile} in place from {@code request}. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "permissionsLevel", ignore = true)
    void applyUpdate(@MappingTarget AdminProfile profile, AdminProfileUpdateRequest request);
}
