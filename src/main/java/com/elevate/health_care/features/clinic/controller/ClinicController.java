package com.elevate.health_care.features.clinic.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.dto.CreateClinicRequest;
import com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse;
import com.elevate.health_care.features.clinic.dto.UpdateClinicRequest;
import com.elevate.health_care.features.clinic.service.ClinicService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public and administrative endpoints for Clinic aggregates.
 * Mapped at {@code /v1/clinics} (effective path {@code /api/v1/clinics}).
 */
@RestController
@RequestMapping("/v1/clinics")
@RequiredArgsConstructor
public class ClinicController {

    private final ClinicService clinicService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BaseResponseBody<ClinicResponse>> createClinic(
            @Valid @RequestBody CreateClinicRequest request) {
        ClinicResponse response = clinicService.createClinic(request);
        return ResponseEntity
                .created(URI.create("/api/v1/clinics/" + response.id()))
                .body(BaseResponseBody.success(response, "Clinic created", HttpStatus.CREATED));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BaseResponseBody<ClinicResponse>> getClinic(@PathVariable UUID id) {
        ClinicResponse response = clinicService.getClinicById(id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('CLINIC_ADMIN')")
    public ResponseEntity<BaseResponseBody<ClinicResponse>> updateClinic(
            @PathVariable UUID id,
            @AuthenticationPrincipal AppUser principal,
            @Valid @RequestBody UpdateClinicRequest request) {
        ClinicResponse response = clinicService.updateClinic(id, request, principal.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Clinic updated", HttpStatus.OK));
    }

    @GetMapping("/{id}/doctors")
    public ResponseEntity<BaseResponseBody<List<DoctorAffiliationResponse>>> getAffiliatedDoctors(
            @PathVariable UUID id) {
        List<DoctorAffiliationResponse> response = clinicService.listAffiliatedDoctors(id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }
}
