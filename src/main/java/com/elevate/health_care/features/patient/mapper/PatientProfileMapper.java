package com.elevate.health_care.features.patient.mapper;

import com.elevate.health_care.features.patient.dto.DependentRequest;
import com.elevate.health_care.features.patient.dto.DependentResponse;
import com.elevate.health_care.features.patient.dto.InsuranceRequest;
import com.elevate.health_care.features.patient.dto.InsuranceResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileUpdateRequest;
import com.elevate.health_care.features.patient.entity.Dependent;
import com.elevate.health_care.features.patient.entity.InsurancePlan;
import com.elevate.health_care.features.patient.entity.PatientProfile;
import java.util.List;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValueMappingStrategy;

/** MapStruct {@code PatientProfile} Entity &lt;-&gt; DTO mapper (CLAUDE.md §6). */
@Mapper(componentModel = "spring")
public interface PatientProfileMapper {

    @Mapping(target = "name", source = "user.name")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "phone", source = "user.phone")
    PatientProfileResponse toResponse(PatientProfile profile);

    /** Mutates the update-eligible fields of {@code profile} in place from {@code request}. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "dependents", ignore = true)
    void applyUpdate(@MappingTarget PatientProfile profile, PatientProfileUpdateRequest request);

    DependentResponse toDependentResponse(Dependent dependent);

    /** Null source list -&gt; empty response list, matching the previous hand-written behavior. */
    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<DependentResponse> toDependentResponseList(List<Dependent> dependents);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "patient", ignore = true)
    Dependent toDependentEntity(DependentRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "patient", ignore = true)
    void applyDependentUpdate(@MappingTarget Dependent dependent, DependentRequest request);

    InsuranceResponse toInsuranceResponse(InsurancePlan plan);

    InsurancePlan toInsurancePlan(InsuranceRequest request);
}
