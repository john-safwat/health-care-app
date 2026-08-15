package com.elevate.health_care.features.review.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.clinic.entity.Clinic;
import com.elevate.health_care.features.clinic.repository.ClinicRepository;
import com.elevate.health_care.features.reservation.entity.Reservation;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.repository.ReservationRepository;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepository;
    private final ReservationRepository reservationRepository;
    private final ReviewMapper reviewMapper;
    private final AuthRepository authRepository;
    private final ClinicRepository clinicRepository;

    @Override
    @Transactional
    public ReviewResponse createReview(UUID patientId, CreateReviewRequest request) {
        Reservation reservation = reservationRepository.findById(request.reservationId())
                .orElseThrow(EntityNotFoundException::new);

        if (!reservation.getPatientId().equals(patientId)) {
            throw new EntityNotFoundException();
        }

        if (reservation.getStatus() != ReservationStatus.COMPLETED) {
            throw new IllegalStateException("Reviews can only be submitted for completed appointments.");
        }

        if (reviewRepository.existsByReservationId(request.reservationId())) {
            throw new IllegalStateException("A review has already been submitted for this appointment.");
        }

        Review review = reviewMapper.toEntity(request);
        review.setPatientId(patientId);
        review.setDoctorId(reservation.getDoctorId());
        review.setClinicId(reservation.getClinicId());

        Review saved = reviewRepository.save(review);
        return buildResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewSummaryResponse getDoctorReviews(UUID doctorId) {
        List<Review> reviews = reviewRepository.findByDoctorIdOrderByCreatedAtDesc(doctorId);
        double avg = calculateAverage(reviews);
        List<ReviewResponse> responseList = reviews.stream().map(this::buildResponse).toList();
        return new ReviewSummaryResponse(avg, reviews.size(), responseList);
    }

    @Override
    @Transactional(readOnly = true)
    public ReviewSummaryResponse getClinicReviews(UUID clinicId) {
        List<Review> reviews = reviewRepository.findByClinicIdOrderByCreatedAtDesc(clinicId);
        double avg = calculateAverage(reviews);
        List<ReviewResponse> responseList = reviews.stream().map(this::buildResponse).toList();
        return new ReviewSummaryResponse(avg, reviews.size(), responseList);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewResponse> listMyReviews(UUID patientId) {
        List<Review> reviews = reviewRepository.findByPatientIdOrderByCreatedAtDesc(patientId);
        return reviews.stream().map(this::buildResponse).toList();
    }

    @Override
    @Transactional
    public void deleteReview(UUID patientId, UUID reviewId) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(EntityNotFoundException::new);

        if (!review.getPatientId().equals(patientId)) {
            throw new EntityNotFoundException();
        }

        reviewRepository.delete(review);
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
            AppUser patientUser = authRepository.findById(r.getPatientId()).orElse(null);
            patientName = (patientUser != null) ? patientUser.getName() : "Patient";
        }

        AppUser doctorUser = authRepository.findById(r.getDoctorId()).orElse(null);
        String doctorName = (doctorUser != null) ? doctorUser.getName() : null;

        String clinicName = null;
        if (r.getClinicId() != null) {
            Clinic clinic = clinicRepository.findById(r.getClinicId()).orElse(null);
            clinicName = (clinic != null) ? clinic.getName() : null;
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
