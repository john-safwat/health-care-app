package com.elevate.health_care.features.admin.service;

import com.elevate.health_care.features.admin.dto.ClinicApprovalRequest;
import com.elevate.health_care.features.admin.dto.DashboardStatsResponse;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import java.util.List;
import java.util.UUID;

public interface AdminDashboardService {

    DashboardStatsResponse getDashboardStats();

    List<ClinicResponse> listClinics(ApprovalStatus status);

    ClinicResponse approveClinic(UUID clinicId);

    ClinicResponse rejectClinic(UUID clinicId, ClinicApprovalRequest request);

    List<UserSummaryResponse> listUsers(String role, String search);

    void moderateReview(UUID reviewId);
}
