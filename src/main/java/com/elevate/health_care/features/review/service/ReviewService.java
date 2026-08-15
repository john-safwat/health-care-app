package com.elevate.health_care.features.review.service;

import com.elevate.health_care.features.review.dto.CreateReviewRequest;
import com.elevate.health_care.features.review.dto.ReviewResponse;
import com.elevate.health_care.features.review.dto.ReviewSummaryResponse;
import java.util.List;
import java.util.UUID;

public interface ReviewService {

    ReviewResponse createReview(UUID patientId, CreateReviewRequest request);

    ReviewSummaryResponse getDoctorReviews(UUID doctorId);

    ReviewSummaryResponse getClinicReviews(UUID clinicId);

    List<ReviewResponse> listMyReviews(UUID patientId);

    void deleteReview(UUID patientId, UUID reviewId);
}
