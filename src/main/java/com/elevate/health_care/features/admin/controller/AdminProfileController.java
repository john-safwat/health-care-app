package com.elevate.health_care.features.admin.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.admin.dto.AdminProfileResponse;
import com.elevate.health_care.features.admin.dto.AdminProfileUpdateRequest;
import com.elevate.health_care.features.admin.service.AdminProfileService;
import com.elevate.health_care.features.auth.enitity.AppUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Self-service admin-profile endpoints. {@code adminId} is always the authenticated principal's
 * id ({@code AdminProfile.id == AppUser.id} via {@code @MapsId}) — an admin can only ever
 * read/write their own profile. Scoped to the platform-wide {@code AdminProfile} only —
 * {@code ClinicAdminProfile} has no controller yet.
 *
 * <p>Mapped at {@code /v1/admins}, not {@code /api/v1/admins} — see
 * {@code PatientProfileController}'s javadoc for why (context-path already adds {@code /api}).
 */
@RestController
@RequestMapping("/v1/admins")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminProfileController {

    private final AdminProfileService adminProfileService;

    @GetMapping("/me")
    public ResponseEntity<BaseResponseBody<AdminProfileResponse>> getMyProfile(
            @AuthenticationPrincipal AppUser principal) {
        AdminProfileResponse response = adminProfileService.getMyProfile(principal.getId());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PatchMapping("/me")
    public ResponseEntity<BaseResponseBody<AdminProfileResponse>> updateMyProfile(
            @AuthenticationPrincipal AppUser principal, @Valid @RequestBody AdminProfileUpdateRequest request) {
        AdminProfileResponse response = adminProfileService.updateMyProfile(principal.getId(), request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Profile updated", HttpStatus.OK));
    }
}
