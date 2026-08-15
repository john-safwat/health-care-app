package com.elevate.health_care.features.availability.service;

import com.elevate.health_care.features.availability.dto.ClinicSearchCriteria;
import com.elevate.health_care.features.availability.dto.ClinicSearchResult;
import com.elevate.health_care.features.availability.dto.DoctorSearchCriteria;
import com.elevate.health_care.features.availability.dto.DoctorSearchResult;
import com.elevate.health_care.features.clinic.service.ClinicService;
import com.elevate.health_care.features.doctor.service.DoctorProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private final DoctorProfileService doctorProfileService;
    private final ClinicService clinicService;

    @Override
    @Transactional(readOnly = true)
    public Page<DoctorSearchResult> searchDoctors(DoctorSearchCriteria criteria, Pageable pageable) {
        return doctorProfileService.searchDoctors(criteria, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClinicSearchResult> searchClinics(ClinicSearchCriteria criteria, Pageable pageable) {
        return clinicService.searchClinics(criteria, pageable);
    }
}
