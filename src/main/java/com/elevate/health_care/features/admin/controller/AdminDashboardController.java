package com.elevate.health_care.features.admin.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.admin.dto.ClinicApprovalRequest;
import com.elevate.health_care.features.admin.dto.DashboardStatsResponse;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.admin.service.AdminDashboardService;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Platform administrator management and system-wide overview endpoints.
 * Gated to {@code ADMIN} role. Mapped at {@code /v1/admins}.
 */
@RestController
@RequestMapping("/v1/admins")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final AdminDashboardService adminDashboardService;

    @GetMapping("/dashboard/stats")
    public ResponseEntity<BaseResponseBody<DashboardStatsResponse>> getDashboardStats() {
        DashboardStatsResponse response = adminDashboardService.getDashboardStats();
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @GetMapping("/clinics")
    public ResponseEntity<BaseResponseBody<org.springframework.data.domain.Page<ClinicResponse>>> listClinics(
            @RequestParam(required = false) ApprovalStatus status,
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<ClinicResponse> response = adminDashboardService.listClinics(status, pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @PatchMapping("/clinics/{id}/approve")
    public ResponseEntity<BaseResponseBody<ClinicResponse>> approveClinic(
            @PathVariable UUID id) {
        ClinicResponse response = adminDashboardService.approveClinic(id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Clinic approved", HttpStatus.OK));
    }

    @PatchMapping("/clinics/{id}/reject")
    public ResponseEntity<BaseResponseBody<ClinicResponse>> rejectClinic(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) ClinicApprovalRequest request) {
        ClinicResponse response = adminDashboardService.rejectClinic(id, request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "Clinic rejected", HttpStatus.OK));
    }

    @GetMapping("/users")
    public ResponseEntity<BaseResponseBody<org.springframework.data.domain.Page<UserSummaryResponse>>> listUsers(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String search,
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<UserSummaryResponse> response = adminDashboardService.listUsers(role, search, pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<BaseResponseBody<Void>> moderateReview(
            @PathVariable UUID id) {
        adminDashboardService.moderateReview(id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(null, "Review deleted by admin", HttpStatus.OK));
    }
}
