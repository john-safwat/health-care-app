package com.elevate.health_care.features.doctor.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.doctor.dto.CredentialRequest;
import com.elevate.health_care.features.doctor.dto.CredentialResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileUpdateRequest;
import com.elevate.health_care.features.doctor.service.DoctorProfileService;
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
 * Self-service doctor-profile endpoints. {@code doctorId} is always the authenticated
 * principal's id ({@code DoctorProfile.id == AppUser.id} via {@code @MapsId}) — a doctor can
 * only ever read/write their own profile and credentials.
 *
 * <p>Mapped at {@code /v1/doctors}, not {@code /api/v1/doctors} — see
 * {@code PatientProfileController}'s javadoc for why (context-path already adds {@code /api}).
 */
@RestController
@RequestMapping("/v1/doctors")
@RequiredArgsConstructor
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorProfileController {

    private final DoctorProfileService doctorProfileService;

    private final ClinicService clinicService;

    @GetMapping("/me")
    public ResponseEntity<BaseResponseBody<DoctorProfileResponse>> getMyProfile(
            @AuthenticationPrincipal AppUser principal) {
        DoctorProfileResponse response = doctorProfileService.getMyProfile(principal.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PatchMapping("/me")
    public ResponseEntity<BaseResponseBody<DoctorProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal AppUser principal, @Valid @RequestBody DoctorProfileUpdateRequest request) {
        DoctorProfileResponse response = doctorProfileService.updateMyProfile(principal.getId(), request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Profile updated", HttpStatus.OK));
    }

    @PostMapping("/me/credentials")
    public ResponseEntity<BaseResponseBody<CredentialResponse>> addCredential(
            @AuthenticationPrincipal AppUser principal, @Valid @RequestBody CredentialRequest request) {
        CredentialResponse response = doctorProfileService.addCredential(principal.getId(), request);
        return ResponseEntity
                .created(URI.create("/api/v1/doctors/me/credentials/" + response.id()))
                .body(BaseResponseBody.success(response, "Credential added", HttpStatus.CREATED));
    }

    @DeleteMapping("/me/credentials/{credentialId}")
    public ResponseEntity<BaseResponseBody<Void>> removeCredential(
            @AuthenticationPrincipal AppUser principal, @PathVariable UUID credentialId) {
        doctorProfileService.removeCredential(principal.getId(), credentialId);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(null, "Credential removed successfully", HttpStatus.OK));
    }

    @GetMapping("/me/affiliations")
    public ResponseEntity<BaseResponseBody<java.util.List<com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse>>> getMyAffiliations(
            @AuthenticationPrincipal AppUser principal) {
        java.util.List<com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse> response =
                clinicService.listDoctorAffiliations(principal.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PostMapping("/me/affiliations/{affiliationId}/respond")
    public ResponseEntity<BaseResponseBody<com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse>> respondToAffiliation(
            @AuthenticationPrincipal AppUser principal,
            @PathVariable UUID affiliationId,
            @Valid @RequestBody com.elevate.health_care.features.clinic.dto.AffiliationResponseRequest request) {
        com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse response =
                clinicService.respondToInvite(affiliationId, principal.getId(), request.accept());
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(response, "Affiliation response recorded", HttpStatus.OK));
    }
}
