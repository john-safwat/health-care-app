package com.elevate.health_care.features.availability.service;

import com.elevate.health_care.features.availability.dto.ClinicSearchCriteria;
import com.elevate.health_care.features.availability.dto.ClinicSearchResult;
import com.elevate.health_care.features.availability.dto.DoctorSearchCriteria;
import com.elevate.health_care.features.availability.dto.DoctorSearchResult;
import java.util.List;

public interface SearchService {

    List<DoctorSearchResult> searchDoctors(DoctorSearchCriteria criteria);

    List<ClinicSearchResult> searchClinics(ClinicSearchCriteria criteria);
}
