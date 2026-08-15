package com.elevate.health_care.features.availability.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.availability.dto.ClinicSearchCriteria;
import com.elevate.health_care.features.availability.dto.ClinicSearchResult;
import com.elevate.health_care.features.availability.dto.DoctorSearchCriteria;
import com.elevate.health_care.features.availability.dto.DoctorSearchResult;
import com.elevate.health_care.features.availability.service.SearchService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public multi-criteria search endpoints for doctors and clinics.
 * Mapped at {@code /v1/search}.
 */
@RestController
@RequestMapping("/v1/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping("/doctors")
    public ResponseEntity<BaseResponseBody<List<DoctorSearchResult>>> searchDoctors(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String specialty,
            @RequestParam(required = false) UUID clinicId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate availableDate) {
        DoctorSearchCriteria criteria = new DoctorSearchCriteria(
                query, specialty, clinicId, city, minPrice, maxPrice, availableDate
        );
        List<DoctorSearchResult> results = searchService.searchDoctors(criteria);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(results, "OK", HttpStatus.OK));
    }

    @GetMapping("/clinics")
    public ResponseEntity<BaseResponseBody<List<ClinicSearchResult>>> searchClinics(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String specialty,
            @RequestParam(required = false) String city) {
        ClinicSearchCriteria criteria = new ClinicSearchCriteria(query, specialty, city);
        List<ClinicSearchResult> results = searchService.searchClinics(criteria);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(results, "OK", HttpStatus.OK));
    }
}
