package com.elevate.health_care.features.admin.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final PatientProfileRepository patientProfileRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final ClinicRepository clinicRepository;
    private final ReservationRepository reservationRepository;
    private final ReviewRepository reviewRepository;
    private final AuthRepository authRepository;
    private final ClinicMapper clinicMapper;

    @Override
    @Transactional(readOnly = true)
    public DashboardStatsResponse getDashboardStats() {
        long totalPatients = patientProfileRepository.count();
        long totalDoctors = doctorProfileRepository.count();
        long totalClinics = clinicRepository.count();
        long pendingClinics = clinicRepository.findByApprovalStatus(ApprovalStatus.PENDING).size();

        List<Reservation> reservations = reservationRepository.findAll();
        long totalReservations = reservations.size();
        long totalReviews = reviewRepository.count();

        Map<ReservationStatus, Long> statusCounts = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus status : ReservationStatus.values()) {
            statusCounts.put(status, 0L);
        }
        for (Reservation r : reservations) {
            statusCounts.put(r.getStatus(), statusCounts.getOrDefault(r.getStatus(), 0L) + 1);
        }

        BigDecimal totalRevenue = reservations.stream()
                .filter(r -> r.getStatus() == ReservationStatus.COMPLETED)
                .map(Reservation::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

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
    public List<ClinicResponse> listClinics(ApprovalStatus status) {
        List<Clinic> clinics = (status != null)
                ? clinicRepository.findByApprovalStatus(status)
                : clinicRepository.findAll();

        return clinics.stream().map(clinicMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public ClinicResponse approveClinic(UUID clinicId) {
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(EntityNotFoundException::new);

        clinic.setApprovalStatus(ApprovalStatus.APPROVED);
        Clinic saved = clinicRepository.save(clinic);
        return clinicMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public ClinicResponse rejectClinic(UUID clinicId, ClinicApprovalRequest request) {
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(EntityNotFoundException::new);

        clinic.setApprovalStatus(ApprovalStatus.REJECTED);
        Clinic saved = clinicRepository.save(clinic);
        return clinicMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserSummaryResponse> listUsers(String role, String search) {
        List<AppUser> users = authRepository.findAll();

        return users.stream()
                .filter(u -> {
                    if (role != null && !role.isBlank()) {
                        boolean hasRole = u.getRoles() != null && u.getRoles().stream().anyMatch(r ->
                                r.name().equalsIgnoreCase(role) ||
                                r.name().equalsIgnoreCase("ROLE_" + role) ||
                                r.getValue().equalsIgnoreCase(role));
                        if (!hasRole) {
                            return false;
                        }
                    }
                    if (search != null && !search.isBlank()) {
                        String q = search.toLowerCase();
                        boolean nameMatch = u.getName() != null && u.getName().toLowerCase().contains(q);
                        boolean emailMatch = u.getEmail() != null && u.getEmail().toLowerCase().contains(q);
                        boolean phoneMatch = u.getPhone() != null && u.getPhone().toLowerCase().contains(q);
                        return nameMatch || emailMatch || phoneMatch;
                    }
                    return true;
                })
                .map(u -> new UserSummaryResponse(
                        u.getId(),
                        u.getName(),
                        u.getEmail(),
                        u.getPhone(),
                        (u.getRoles() != null && !u.getRoles().isEmpty())
                                ? u.getRoles().iterator().next().name()
                                : null,
                        u.getCreatedAt()
                ))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void moderateReview(UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(EntityNotFoundException::new);
        reviewRepository.delete(review);
    }
}
