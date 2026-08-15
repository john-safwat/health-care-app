package com.elevate.health_care.features.specialty.mapper;

import com.elevate.health_care.features.specialty.dto.CreateSpecialtyRequest;
import com.elevate.health_care.features.specialty.dto.SpecialtyDetailResponse;
import com.elevate.health_care.features.specialty.dto.SpecialtyResponse;
import com.elevate.health_care.features.specialty.dto.UpdateSpecialtyRequest;
import com.elevate.health_care.features.specialty.entity.Specialty;
import java.util.Locale;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface SpecialtyMapper {

    @Mapping(source = "active", target = "isActive")
    SpecialtyDetailResponse toDetailResponse(Specialty specialty);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(source = "isActive", target = "active")
    Specialty toEntity(CreateSpecialtyRequest request);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "code", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "updatedBy", ignore = true)
    @Mapping(source = "isActive", target = "active")
    void applyUpdate(@MappingTarget Specialty specialty, UpdateSpecialtyRequest request);

    default SpecialtyResponse toLocalizedResponse(Specialty specialty, Locale locale) {
        if (specialty == null) return null;
        boolean isArabic = locale != null && "ar".equalsIgnoreCase(locale.getLanguage());
        String name = isArabic ? specialty.getNameAr() : specialty.getNameEn();
        String description = isArabic ? specialty.getDescriptionAr() : specialty.getDescriptionEn();
        return new SpecialtyResponse(
                specialty.getId(),
                specialty.getCode(),
                name,
                description,
                specialty.getIconUrl(),
                specialty.isActive()
        );
    }
}
