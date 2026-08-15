package com.elevate.health_care.features.admin.service;

import com.elevate.health_care.features.admin.dto.ClinicApprovalRequest;
import com.elevate.health_care.features.admin.dto.DashboardStatsResponse;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import com.elevate.health_care.features.clinic.service.ClinicService;
import com.elevate.health_care.features.doctor.service.DoctorProfileService;
import com.elevate.health_care.features.patient.service.PatientProfileService;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.service.ReservationService;
import com.elevate.health_care.features.review.service.ReviewService;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final PatientProfileService patientProfileService;
    private final DoctorProfileService doctorProfileService;
    private final ClinicService clinicService;
    private final ReservationService reservationService;
    private final ReviewService reviewService;
    private final UserDirectoryService userDirectoryService;

    @Override
    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats() {
        long totalPatients = patientProfileService.countPatients();
        long totalDoctors = doctorProfileService.countDoctors();
        long totalClinics = clinicService.countClinics();
        long pendingClinics = clinicService.countPendingClinics();

        long totalReservations = reservationService.countReservations();
        long totalReviews = reviewService.countReviews();

        Map<ReservationStatus, Long> statusCounts = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus status : ReservationStatus.values()) {
            statusCounts.put(status, reservationService.countReservationsByStatus(status));
        }

        BigDecimal totalRevenue = reservationService.sumCompletedRevenue();

        return new DashboardStatsResponse(
                totalPatients,
                totalDoctors,
                totalClinics,
                pendingClinics,
                totalReservations,
                totalReviews,
                totalRevenue,
                statusCounts
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClinicResponse> listClinics(ApprovalStatus status, Pageable pageable) {
        return clinicService.listClinics(status, pageable);
    }

    @Override
    @Transactional
    public ClinicResponse approveClinic(UUID clinicId) {
        return clinicService.approveClinic(clinicId);
    }

    @Override
    @Transactional
    public ClinicResponse rejectClinic(UUID clinicId, ClinicApprovalRequest request) {
        return clinicService.rejectClinic(clinicId, request != null ? request.reason() : null);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserSummaryResponse> listUsers(String role, String search, Pageable pageable) {
        return userDirectoryService.searchUsers(role, search, pageable);
    }

    @Override
    @Transactional
    public void moderateReview(UUID reviewId) {
        reviewService.deleteReviewByAdmin(reviewId);
    }
}
