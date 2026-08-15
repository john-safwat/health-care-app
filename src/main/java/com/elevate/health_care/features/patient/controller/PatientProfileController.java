package com.elevate.health_care.features.patient.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.patient.dto.DependentRequest;
import com.elevate.health_care.features.patient.dto.DependentResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileUpdateRequest;
import com.elevate.health_care.features.patient.service.PatientProfileService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Self-service patient-profile endpoints. {@code patientId} is always the authenticated
 * principal's id ({@code PatientProfile.id == AppUser.id} via {@code @MapsId}) — a patient can
 * only ever read/write their own profile and dependents.
 *
 * <p>Mapped at {@code /v1/patients}, not {@code /api/v1/patients} — {@code server.servlet.context-path=/api}
 * (application.properties) already prefixes every mapping with {@code /api}, so the effective,
 * client-facing path is {@code /api/v1/patients/...} without repeating it here (same convention
 * {@code HomeController}'s {@code /main/hello} + {@code SecurityConstants.publicApis()} already use).
 */
@RestController
@RequestMapping("/v1/patients")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
public class PatientProfileController {

    private final PatientProfileService patientProfileService;

    @GetMapping("/me")
    public ResponseEntity<BaseResponseBody<PatientProfileResponse>> getMyProfile(
            @AuthenticationPrincipal AppUser principal) {
        PatientProfileResponse response = patientProfileService.getMyProfile(principal.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PatchMapping("/me")
    public ResponseEntity<BaseResponseBody<PatientProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal AppUser principal, @Valid @RequestBody PatientProfileUpdateRequest request) {
        PatientProfileResponse response = patientProfileService.updateMyProfile(principal.getId(), request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Profile updated", HttpStatus.OK));
    }

    @PostMapping("/me/dependents")
    public ResponseEntity<BaseResponseBody<DependentResponse>> addDependent(
            @AuthenticationPrincipal AppUser principal, @Valid @RequestBody DependentRequest request) {
        DependentResponse response = patientProfileService.addDependent(principal.getId(), request);
        return ResponseEntity
                .created(URI.create("/api/v1/patients/me/dependents/" + response.id()))
                .body(BaseResponseBody.success(response, "Dependent added", HttpStatus.CREATED));
    }

    @PatchMapping("/me/dependents/{dependentId}")
    public ResponseEntity<BaseResponseBody<DependentResponse>> updateDependent(
            @AuthenticationPrincipal AppUser principal, @PathVariable UUID dependentId,
            @Valid @RequestBody DependentRequest request) {
        DependentResponse response =
                patientProfileService.updateDependent(principal.getId(), dependentId, request);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(response, "Dependent updated", HttpStatus.OK));
    }

    @DeleteMapping("/me/dependents/{dependentId}")
    public ResponseEntity<BaseResponseBody<Void>> removeDependent(
            @AuthenticationPrincipal AppUser principal, @PathVariable UUID dependentId) {
        patientProfileService.removeDependent(principal.getId(), dependentId);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(null, "Dependent removed successfully", HttpStatus.OK));
    }
}
