package com.elevate.health_care.features.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceImplTest {

    @Mock
    private PatientProfileService patientProfileService;
    @Mock
    private DoctorProfileService doctorProfileService;
    @Mock
    private ClinicService clinicService;
    @Mock
    private ReservationService reservationService;
    @Mock
    private ReviewService reviewService;
    @Mock
    private UserDirectoryService userDirectoryService;

    private AdminDashboardServiceImpl adminDashboardService;

    @BeforeEach
    void setUp() {
        adminDashboardService = new AdminDashboardServiceImpl(
                patientProfileService,
                doctorProfileService,
                clinicService,
                reservationService,
                reviewService,
                userDirectoryService
        );
    }

    @Test
    void getDashboardStats_aggregatesCountersAndRevenue() {
        when(patientProfileService.countPatients()).thenReturn(10L);
        when(doctorProfileService.countDoctors()).thenReturn(5L);
        when(clinicService.countClinics()).thenReturn(3L);
        when(clinicService.countPendingClinics()).thenReturn(1L);

        when(reservationService.countReservations()).thenReturn(2L);
        when(reservationService.countReservationsByStatus(ReservationStatus.COMPLETED)).thenReturn(1L);
        when(reservationService.countReservationsByStatus(ReservationStatus.CONFIRMED)).thenReturn(1L);
        when(reservationService.countReservationsByStatus(ReservationStatus.PENDING_CONFIRMATION)).thenReturn(0L);
        when(reservationService.countReservationsByStatus(ReservationStatus.CANCELLED)).thenReturn(0L);
        when(reservationService.sumCompletedRevenue()).thenReturn(BigDecimal.valueOf(300));

        when(reviewService.countReviews()).thenReturn(8L);

        DashboardStatsResponse stats = adminDashboardService.getDashboardStats();

        assertNotNull(stats);
        assertEquals(10L, stats.totalPatients());
        assertEquals(5L, stats.totalDoctors());
        assertEquals(3L, stats.totalClinics());
        assertEquals(1L, stats.pendingClinics());
        assertEquals(2L, stats.totalReservations());
        assertEquals(8L, stats.totalReviews());
        assertEquals(BigDecimal.valueOf(300), stats.totalRevenue());
        assertEquals(1L, stats.reservationsByStatus().get(ReservationStatus.COMPLETED));
        assertEquals(1L, stats.reservationsByStatus().get(ReservationStatus.CONFIRMED));
    }

    @Test
    void approveClinic_delegatesToClinicService() {
        UUID clinicId = UUID.randomUUID();
        ClinicResponse clinic = new ClinicResponse(
                clinicId, "Test Clinic", null, "+201000000000",
                List.of(), List.of(), List.of(), List.of(),
                BigDecimal.ZERO, ApprovalStatus.APPROVED, "UTC",
                Instant.now(), Instant.now()
        );

        when(clinicService.approveClinic(clinicId)).thenReturn(clinic);

        ClinicResponse response = adminDashboardService.approveClinic(clinicId);

        assertEquals(ApprovalStatus.APPROVED, response.approvalStatus());
    }

    @Test
    void rejectClinic_delegatesToClinicService() {
        UUID clinicId = UUID.randomUUID();
        ClinicResponse clinic = new ClinicResponse(
                clinicId, "Test Clinic", null, "+201000000000",
                List.of(), List.of(), List.of(), List.of(),
                BigDecimal.ZERO, ApprovalStatus.REJECTED, "UTC",
                Instant.now(), Instant.now()
        );

        ClinicApprovalRequest request = new ClinicApprovalRequest("Incomplete documentation");
        when(clinicService.rejectClinic(clinicId, "Incomplete documentation")).thenReturn(clinic);

        ClinicResponse response = adminDashboardService.rejectClinic(clinicId, request);

        assertEquals(ApprovalStatus.REJECTED, response.approvalStatus());
    }

    @Test
    void listUsers_delegatesToUserDirectoryService() {
        UUID userId = UUID.randomUUID();
        UserSummaryResponse u1 = new UserSummaryResponse(
                userId, "Alice Doctor", "alice@doctor.com", "+201011111111", "DOCTOR", Instant.now()
        );

        Pageable pageable = PageRequest.of(0, 10);
        when(userDirectoryService.searchUsers("DOCTOR", null, pageable))
                .thenReturn(new PageImpl<>(List.of(u1), pageable, 1));

        Page<UserSummaryResponse> doctors = adminDashboardService.listUsers("DOCTOR", null, pageable);
        assertEquals(1, doctors.getContent().size());
        assertEquals("Alice Doctor", doctors.getContent().get(0).name());
    }

    @Test
    void moderateReview_delegatesToReviewService() {
        UUID reviewId = UUID.randomUUID();

        adminDashboardService.moderateReview(reviewId);

        verify(reviewService).deleteReviewByAdmin(reviewId);
    }
}
