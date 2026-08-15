package com.elevate.health_care.features.admin.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.elevate.health_care.features.admin.dto.ClinicApprovalRequest;
import com.elevate.health_care.features.admin.dto.DashboardStatsResponse;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import com.elevate.health_care.features.clinic.entity.Clinic;
import com.elevate.health_care.features.clinic.mapper.ClinicMapper;
import com.elevate.health_care.features.clinic.repository.ClinicRepository;
import com.elevate.health_care.features.doctor.repository.DoctorProfileRepository;
import com.elevate.health_care.features.patient.repository.PatientProfileRepository;
import com.elevate.health_care.features.reservation.entity.Reservation;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.repository.ReservationRepository;
import com.elevate.health_care.features.review.entity.Review;
import com.elevate.health_care.features.review.repository.ReviewRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceImplTest {

    @Mock
    private PatientProfileRepository patientProfileRepository;
    @Mock
    private DoctorProfileRepository doctorProfileRepository;
    @Mock
    private ClinicRepository clinicRepository;
    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private AuthRepository authRepository;

    private ClinicMapper clinicMapper;
    private AdminDashboardServiceImpl adminDashboardService;

    @BeforeEach
    void setUp() {
        clinicMapper = Mappers.getMapper(ClinicMapper.class);
        adminDashboardService = new AdminDashboardServiceImpl(
                patientProfileRepository,
                doctorProfileRepository,
                clinicRepository,
                reservationRepository,
                reviewRepository,
                authRepository,
                clinicMapper
        );
    }

    @Test
    void getDashboardStats_aggregatesCountersAndRevenue() {
        when(patientProfileRepository.count()).thenReturn(10L);
        when(doctorProfileRepository.count()).thenReturn(5L);
        when(clinicRepository.count()).thenReturn(3L);
        when(clinicRepository.countByApprovalStatus(ApprovalStatus.PENDING)).thenReturn(1L);

        when(reservationRepository.count()).thenReturn(2L);
        when(reservationRepository.countByStatus(ReservationStatus.COMPLETED)).thenReturn(1L);
        when(reservationRepository.countByStatus(ReservationStatus.CONFIRMED)).thenReturn(1L);
        when(reservationRepository.countByStatus(ReservationStatus.PENDING_CONFIRMATION)).thenReturn(0L);
        when(reservationRepository.countByStatus(ReservationStatus.CANCELLED)).thenReturn(0L);
        when(reservationRepository.sumPriceByStatus(ReservationStatus.COMPLETED)).thenReturn(BigDecimal.valueOf(300));

        when(reviewRepository.count()).thenReturn(8L);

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
    void approveClinic_setsApproved() {
        UUID clinicId = UUID.randomUUID();
        Clinic clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Test Clinic");
        clinic.setApprovalStatus(ApprovalStatus.PENDING);

        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
        when(clinicRepository.save(any(Clinic.class))).thenAnswer(i -> i.getArgument(0));

        ClinicResponse response = adminDashboardService.approveClinic(clinicId);

        assertEquals(ApprovalStatus.APPROVED, response.approvalStatus());
    }

    @Test
    void rejectClinic_setsRejected() {
        UUID clinicId = UUID.randomUUID();
        Clinic clinic = new Clinic();
        clinic.setId(clinicId);
        clinic.setName("Test Clinic");
        clinic.setApprovalStatus(ApprovalStatus.PENDING);

        when(clinicRepository.findById(clinicId)).thenReturn(Optional.of(clinic));
        when(clinicRepository.save(any(Clinic.class))).thenAnswer(i -> i.getArgument(0));

        ClinicApprovalRequest request = new ClinicApprovalRequest("Incomplete documentation");
        ClinicResponse response = adminDashboardService.rejectClinic(clinicId, request);

        assertEquals(ApprovalStatus.REJECTED, response.approvalStatus());
    }

    @Test
    void listUsers_filtersByRoleAndSearch() {
        AppUser u1 = new AppUser();
        u1.setId(UUID.randomUUID());
        u1.setName("Alice Doctor");
        u1.setEmail("alice@doctor.com");
        u1.setPhone("+201011111111");
        u1.setRoles(java.util.Set.of(com.elevate.health_care.features.auth.enitity.UserRoles.DOCTOR));
        u1.setCreatedAt(Instant.now());

        when(authRepository.findAll(any(org.springframework.data.jpa.domain.Specification.class), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(u1)));

        org.springframework.data.domain.Page<UserSummaryResponse> doctors =
                adminDashboardService.listUsers("DOCTOR", null, org.springframework.data.domain.PageRequest.of(0, 10));
        assertEquals(1, doctors.getContent().size());
        assertEquals("Alice Doctor", doctors.getContent().get(0).name());
    }

    @Test
    void moderateReview_deletesReview() {
        UUID reviewId = UUID.randomUUID();
        Review review = new Review();
        review.setId(reviewId);

        when(reviewRepository.findById(reviewId)).thenReturn(Optional.of(review));

        adminDashboardService.moderateReview(reviewId);

        verify(reviewRepository).delete(review);
    }
}
