package com.elevate.health_care.features.review.service;

import com.elevate.health_care.features.review.dto.CreateReviewRequest;
import com.elevate.health_care.features.review.dto.ReviewResponse;
import com.elevate.health_care.features.review.dto.ReviewSummaryResponse;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReviewService {

    ReviewResponse createReview(UUID patientId, CreateReviewRequest request);

    ReviewSummaryResponse getDoctorReviews(UUID doctorId, Pageable pageable);

    ReviewSummaryResponse getClinicReviews(UUID clinicId, Pageable pageable);

    Page<ReviewResponse> listMyReviews(UUID patientId, Pageable pageable);

    void deleteReview(UUID patientId, UUID reviewId);

    void deleteReviewByAdmin(UUID reviewId);

    long countReviews();
}
