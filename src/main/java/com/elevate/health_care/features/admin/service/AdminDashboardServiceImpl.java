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
        long pendingClinics = clinicRepository.countByApprovalStatus(ApprovalStatus.PENDING);

        long totalReservations = reservationRepository.count();
        long totalReviews = reviewRepository.count();

        Map<ReservationStatus, Long> statusCounts = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus status : ReservationStatus.values()) {
            statusCounts.put(status, reservationRepository.countByStatus(status));
        }

        BigDecimal totalRevenue = reservationRepository.sumPriceByStatus(ReservationStatus.COMPLETED);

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
    public org.springframework.data.domain.Page<ClinicResponse> listClinics(
            ApprovalStatus status, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<Clinic> clinics = (status != null)
                ? clinicRepository.findByApprovalStatus(status, pageable)
                : clinicRepository.findAll(pageable);

        return clinics.map(clinicMapper::toResponse);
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
    public org.springframework.data.domain.Page<UserSummaryResponse> listUsers(
            String role, String search, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.jpa.domain.Specification<AppUser> spec = (root, query, cb) -> {
            java.util.List<jakarta.persistence.criteria.Predicate> predicates = new java.util.ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(root.get("phone")), pattern)
                ));
            }
            if (role != null && !role.isBlank()) {
                String cleanRole = role.trim().toUpperCase();
                if (cleanRole.startsWith("ROLE_")) {
                    cleanRole = cleanRole.substring(5);
                }
                try {
                    com.elevate.health_care.features.auth.enitity.UserRoles userRole =
                            com.elevate.health_care.features.auth.enitity.UserRoles.valueOf(cleanRole);
                    predicates.add(cb.isMember(userRole, root.get("roles")));
                } catch (IllegalArgumentException ignored) {
                }
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };

        org.springframework.data.domain.Page<AppUser> usersPage = authRepository.findAll(spec, pageable);

        return usersPage.map(u -> new UserSummaryResponse(
                u.getId(),
                u.getName(),
                u.getEmail(),
                u.getPhone(),
                (u.getRoles() != null && !u.getRoles().isEmpty())
                        ? u.getRoles().iterator().next().name()
                        : null,
                u.getCreatedAt()
        ));
    }

    @Override
    @Transactional
    public void moderateReview(UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(EntityNotFoundException::new);
        reviewRepository.delete(review);
    }
}
