package com.elevate.health_care.features.specialty.service;

import com.elevate.health_care.features.specialty.dto.CreateSpecialtyRequest;
import com.elevate.health_care.features.specialty.dto.SpecialtyDetailResponse;
import com.elevate.health_care.features.specialty.dto.SpecialtyResponse;
import com.elevate.health_care.features.specialty.dto.UpdateSpecialtyRequest;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public interface SpecialtyService {

    List<SpecialtyResponse> listActiveSpecialties(Locale locale);

    SpecialtyResponse getSpecialtyById(UUID id, Locale locale);

    SpecialtyResponse getSpecialtyByCode(String code, Locale locale);

    SpecialtyDetailResponse createSpecialty(CreateSpecialtyRequest request);

    SpecialtyDetailResponse updateSpecialty(UUID id, UpdateSpecialtyRequest request);
}
