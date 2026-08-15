package com.elevate.health_care.features.admin.service;

import com.elevate.health_care.features.admin.dto.ClinicApprovalRequest;
import com.elevate.health_care.features.admin.dto.DashboardStatsResponse;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminDashboardService {

    DashboardStatsResponse getDashboardStats();

    Page<ClinicResponse> listClinics(ApprovalStatus status, Pageable pageable);

    ClinicResponse approveClinic(UUID clinicId);

    ClinicResponse rejectClinic(UUID clinicId, ClinicApprovalRequest request);

    Page<UserSummaryResponse> listUsers(String role, String search, Pageable pageable);

    void moderateReview(UUID reviewId);
}
