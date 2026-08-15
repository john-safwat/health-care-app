package com.elevate.health_care.features.specialty.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.specialty.dto.CreateSpecialtyRequest;
import com.elevate.health_care.features.specialty.dto.SpecialtyDetailResponse;
import com.elevate.health_care.features.specialty.dto.SpecialtyResponse;
import com.elevate.health_care.features.specialty.dto.UpdateSpecialtyRequest;
import com.elevate.health_care.features.specialty.service.SpecialtyService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public catalog and admin endpoints for Medical Specialties.
 * Mapped at {@code /v1/specialties} (effective path {@code /api/v1/specialties}).
 */
@RestController
@RequestMapping("/v1/specialties")
@RequiredArgsConstructor
public class SpecialtyController {

    private final SpecialtyService specialtyService;

    @GetMapping
    public ResponseEntity<BaseResponseBody<List<SpecialtyResponse>>> listActiveSpecialties(Locale locale) {
        List<SpecialtyResponse> response = specialtyService.listActiveSpecialties(locale);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BaseResponseBody<SpecialtyResponse>> getSpecialty(@PathVariable UUID id, Locale locale) {
        SpecialtyResponse response = specialtyService.getSpecialtyById(id, locale);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BaseResponseBody<SpecialtyDetailResponse>> createSpecialty(
            @Valid @RequestBody CreateSpecialtyRequest request) {
        SpecialtyDetailResponse response = specialtyService.createSpecialty(request);
        return ResponseEntity
                .created(URI.create("/api/v1/specialties/" + response.id()))
                .body(BaseResponseBody.success(response, "Specialty created", HttpStatus.CREATED));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BaseResponseBody<SpecialtyDetailResponse>> updateSpecialty(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSpecialtyRequest request) {
        SpecialtyDetailResponse response = specialtyService.updateSpecialty(id, request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Specialty updated", HttpStatus.OK));
    }
}
