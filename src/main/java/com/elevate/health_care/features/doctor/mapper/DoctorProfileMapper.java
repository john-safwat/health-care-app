package com.elevate.health_care.features.doctor.mapper;

import com.elevate.health_care.features.doctor.dto.CredentialRequest;
import com.elevate.health_care.features.doctor.dto.CredentialResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileUpdateRequest;
import com.elevate.health_care.features.doctor.entity.Credential;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import java.util.List;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValueMappingStrategy;

/** MapStruct {@code DoctorProfile} Entity &lt;-&gt; DTO mapper (CLAUDE.md §6). */
@Mapper(componentModel = "spring")
public interface DoctorProfileMapper {

    @Mapping(target = "name", source = "user.name")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "phone", source = "user.phone")
    DoctorProfileResponse toResponse(DoctorProfile profile);

    /** Mutates the update-eligible fields of {@code profile} in place from {@code request}. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "credentials", ignore = true)
    void applyUpdate(@MappingTarget DoctorProfile profile, DoctorProfileUpdateRequest request);

    CredentialResponse toCredentialResponse(Credential credential);

    /** Null source list -&gt; empty response list, matching the previous hand-written behavior. */
    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<CredentialResponse> toCredentialResponseList(List<Credential> credentials);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "doctor", ignore = true)
    Credential toCredentialEntity(CredentialRequest request);
}
