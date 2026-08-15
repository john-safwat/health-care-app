package com.elevate.health_care.features.admin.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.admin.dto.ClinicAdminProfileResponse;
import com.elevate.health_care.features.admin.dto.ClinicAdminProfileUpdateRequest;
import com.elevate.health_care.features.admin.service.ClinicAdminProfileService;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse;
import com.elevate.health_care.features.clinic.dto.InviteDoctorRequest;
import com.elevate.health_care.features.clinic.service.ClinicService;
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
 * Endpoints for Clinic Administrators (/v1/clinic-admins).
 */
@RestController
@RequestMapping("/v1/clinic-admins")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CLINIC_ADMIN')")
public class ClinicAdminController {

    private final ClinicAdminProfileService clinicAdminProfileService;
    private final ClinicService clinicService;

    @GetMapping("/me")
    public ResponseEntity<BaseResponseBody<ClinicAdminProfileResponse>> getMyProfile(
            @AuthenticationPrincipal AppUser principal) {
        ClinicAdminProfileResponse response = clinicAdminProfileService.getMyProfile(principal.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PatchMapping("/me")
    public ResponseEntity<BaseResponseBody<ClinicAdminProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal AppUser principal,
            @Valid @RequestBody ClinicAdminProfileUpdateRequest request) {
        ClinicAdminProfileResponse response = clinicAdminProfileService.updateMyProfile(principal.getId(), request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Profile updated", HttpStatus.OK));
    }

    @PostMapping("/me/clinic/doctors/invite")
    public ResponseEntity<BaseResponseBody<DoctorAffiliationResponse>> inviteDoctor(
            @AuthenticationPrincipal AppUser principal,
            @Valid @RequestBody InviteDoctorRequest request) {
        UUID clinicId = clinicAdminProfileService.getClinicId(principal.getId());
        if (clinicId == null) {
            throw new IllegalStateException("Clinic admin has not been assigned to a clinic yet");
        }
        DoctorAffiliationResponse response = clinicService.inviteDoctor(clinicId, request.doctorEmail());
        return ResponseEntity
                .created(URI.create("/api/v1/clinic-admins/me/clinic/doctors/" + response.doctorId()))
                .body(BaseResponseBody.success(response, "Doctor invited to clinic", HttpStatus.CREATED));
    }

    @DeleteMapping("/me/clinic/doctors/{doctorId}")
    public ResponseEntity<BaseResponseBody<Void>> removeDoctor(
            @AuthenticationPrincipal AppUser principal,
            @PathVariable UUID doctorId) {
        UUID clinicId = clinicAdminProfileService.getClinicId(principal.getId());
        if (clinicId == null) {
            throw new IllegalStateException("Clinic admin has not been assigned to a clinic yet");
        }
        clinicService.removeDoctorFromRoster(clinicId, doctorId);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(null, "Doctor affiliation removed successfully", HttpStatus.OK));
    }
}
