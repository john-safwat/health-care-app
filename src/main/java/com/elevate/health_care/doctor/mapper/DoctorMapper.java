package com.elevate.health_care.doctor.mapper;

import com.elevate.health_care.doctor.dto.request.AvailabilitySlotRequest;
import com.elevate.health_care.doctor.dto.request.UpdateDoctorRequest;
import com.elevate.health_care.doctor.dto.response.AvailabilitySlotResponse;
import com.elevate.health_care.doctor.dto.response.DoctorResponse;
import com.elevate.health_care.doctor.dto.response.DoctorSummaryResponse;
import com.elevate.health_care.specialty.dto.response.SpecialtyResponse;
import com.elevate.health_care.doctor.entity.Doctor;
import com.elevate.health_care.doctor.entity.DoctorAvailability;
import com.elevate.health_care.specialty.entity.Specialty;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface DoctorMapper {

    Comparator<DoctorAvailability> AVAILABILITY_ORDER = Comparator.comparing(DoctorAvailability::getDayOfWeek)
            .thenComparing(DoctorAvailability::getStartTime);

    Comparator<SpecialtyResponse> SPECIALTY_NAME_ORDER = Comparator.comparing(SpecialtyResponse::name);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "name", source = "user.name")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "phone", source = "user.phone")
    DoctorResponse toResponse(Doctor doctor);

    @Mapping(target = "name", source = "user.name")
    DoctorSummaryResponse toSummary(Doctor doctor);

    AvailabilitySlotResponse toAvailabilityResponse(DoctorAvailability slot);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "doctor", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    DoctorAvailability toAvailabilityEntity(AvailabilitySlotRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "specialties", ignore = true)
    @Mapping(target = "availability", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(target = "onLeave", expression = "java(Boolean.TRUE.equals(request.onLeave()))")
    void applyUpdate(@MappingTarget Doctor doctor, UpdateDoctorRequest request);

    default List<SpecialtyResponse> mapSpecialties(Set<Specialty> specialties) {
        return specialties.stream()
                .map(specialty -> new SpecialtyResponse(specialty.getId(), specialty.getName()))
                .sorted(SPECIALTY_NAME_ORDER)
                .toList();
    }

    default List<AvailabilitySlotResponse> mapAvailability(List<DoctorAvailability> slots) {
        return slots.stream()
                .sorted(AVAILABILITY_ORDER)
                .map(this::toAvailabilityResponse)
                .toList();
    }
}
