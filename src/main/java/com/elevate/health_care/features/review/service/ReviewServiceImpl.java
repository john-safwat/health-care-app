package com.elevate.health_care.features.review.service;

import com.elevate.health_care.common.config.CacheConfig;
import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.service.ClinicService;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.service.ReservationService;
import com.elevate.health_care.features.review.dto.CreateReviewRequest;
import com.elevate.health_care.features.review.dto.ReviewResponse;
import com.elevate.health_care.features.review.dto.ReviewSummaryResponse;
import com.elevate.health_care.features.review.entity.Review;
import com.elevate.health_care.features.review.mapper.ReviewMapper;
import com.elevate.health_care.features.review.repository.ReviewRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final ReservationService reservationService;
    private final ReviewMapper reviewMapper;
    private final UserDirectoryService userDirectoryService;
    private final ClinicService clinicService;

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.CACHE_RATING_SUMMARY, allEntries = true)
    public ReviewResponse createReview(UUID patientId, CreateReviewRequest request) {
        ReservationResponse reservation = reservationService.getReservationDirect(request.reservationId());

        if (!reservation.patientId().equals(patientId)) {
            throw new EntityNotFoundException();
        }

        if (reservation.status() != ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Reviews can only be submitted for completed appointments.");
        }

        if (reviewRepository.existsByReservationId(request.reservationId())) {
            throw new IllegalStateException("A review has already been submitted for this appointment.");
        }

        Review review = reviewMapper.toEntity(request);
        review.setPatientId(patientId);
        review.setDoctorId(reservation.doctorId());
        review.setClinicId(reservation.clinicId());

        Review saved = reviewRepository.save(review);
        return buildResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.CACHE_RATING_SUMMARY, key = "'doc_' + #doctorId + '_' + #pageable.pageNumber + '_' + #pageable.pageSize")
    public ReviewSummaryResponse getDoctorReviews(UUID doctorId, Pageable pageable) {
        Page<Review> reviewsPage = reviewRepository.findByDoctorIdOrderByCreatedAtDesc(doctorId, pageable);
        List<Review> allReviews = reviewRepository.findByDoctorIdOrderByCreatedAtDesc(doctorId);
        double avg = calculateAverage(allReviews);
        Page<ReviewResponse> responsePage = reviewsPage.map(this::buildResponse);
        return new ReviewSummaryResponse(avg, reviewRepository.countByDoctorId(doctorId), responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheConfig.CACHE_RATING_SUMMARY, key = "'clinic_' + #clinicId + '_' + #pageable.pageNumber + '_' + #pageable.pageSize")
    public ReviewSummaryResponse getClinicReviews(UUID clinicId, Pageable pageable) {
        Page<Review> reviewsPage = reviewRepository.findByClinicIdOrderByCreatedAtDesc(clinicId, pageable);
        List<Review> allReviews = reviewRepository.findByClinicIdOrderByCreatedAtDesc(clinicId);
        double avg = calculateAverage(allReviews);
        Page<ReviewResponse> responsePage = reviewsPage.map(this::buildResponse);
        return new ReviewSummaryResponse(avg, reviewRepository.countByClinicId(clinicId), responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReviewResponse> listMyReviews(UUID patientId, Pageable pageable) {
        Page<Review> reviews = reviewRepository.findByPatientIdOrderByCreatedAtDesc(patientId, pageable);
        return reviews.map(this::buildResponse);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.CACHE_RATING_SUMMARY, allEntries = true)
    public void deleteReview(UUID patientId, UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(EntityNotFoundException::new);

        if (!review.getPatientId().equals(patientId)) {
            throw new EntityNotFoundException();
        }

        reviewRepository.delete(review);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.CACHE_RATING_SUMMARY, allEntries = true)
    public void deleteReviewByAdmin(UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(EntityNotFoundException::new);
        reviewRepository.delete(review);
    }

    @Override
    @Transactional(readOnly = true)
    public long countReviews() {
        return reviewRepository.count();
    }

    private double calculateAverage(List<Review> reviews) {
        if (reviews == null || reviews.isEmpty()) {
            return 0.0;
        }
        double sum = reviews.stream().mapToInt(Review::getRating).sum();
        double avg = sum / reviews.size();
        return BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private ReviewResponse buildResponse(Review r) {
        String patientName;
        if (r.isAnonymous()) {
            patientName = "Anonymous Patient";
        } else {
            UserSummaryResponse patientUser = userDirectoryService.getUserSummary(r.getPatientId()).orElse(null);
            patientName = (patientUser != null) ? patientUser.name() : "Patient";
        }

        UserSummaryResponse doctorUser = userDirectoryService.getUserSummary(r.getDoctorId()).orElse(null);
        String doctorName = (doctorUser != null) ? doctorUser.name() : null;

        String clinicName = null;
        if (r.getClinicId() != null) {
            try {
                ClinicResponse clinic = clinicService.getClinicById(r.getClinicId());
                clinicName = (clinic != null) ? clinic.name() : null;
            } catch (Exception ignored) {
            }
        }

        return new ReviewResponse(
                r.getId(),
                r.getReservationId(),
                r.getPatientId(),
                patientName,
                r.getDoctorId(),
                doctorName,
                r.getClinicId(),
                clinicName,
                r.getRating(),
                r.getComment(),
                r.isAnonymous(),
                r.getCreatedAt()
        );
    }
}
