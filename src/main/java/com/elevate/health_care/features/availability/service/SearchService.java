package com.elevate.health_care.features.availability.service;

import com.elevate.health_care.features.availability.dto.ClinicSearchCriteria;
import com.elevate.health_care.features.availability.dto.ClinicSearchResult;
import com.elevate.health_care.features.availability.dto.DoctorSearchCriteria;
import com.elevate.health_care.features.availability.dto.DoctorSearchResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface SearchService {

    Page<DoctorSearchResult> searchDoctors(DoctorSearchCriteria criteria, Pageable pageable);

    Page<ClinicSearchResult> searchClinics(ClinicSearchCriteria criteria, Pageable pageable);
}
