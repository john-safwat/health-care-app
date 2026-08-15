package com.elevate.health_care.features.review.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.review.dto.ReviewSummaryResponse;
import com.elevate.health_care.features.review.service.ReviewService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public review and rating consultation endpoints for doctors and clinics.
 * Mapped at {@code /v1/reviews}.
 */
@RestController
@RequestMapping("/v1/reviews")
@RequiredArgsConstructor
public class PublicReviewController {

    private final ReviewService reviewService;

    @GetMapping("/doctors/{doctorId}")
    public ResponseEntity<BaseResponseBody<ReviewSummaryResponse>> getDoctorReviews(
            @PathVariable UUID doctorId,
            org.springframework.data.domain.Pageable pageable) {
        ReviewSummaryResponse response = reviewService.getDoctorReviews(doctorId, pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @GetMapping("/clinics/{clinicId}")
    public ResponseEntity<BaseResponseBody<ReviewSummaryResponse>> getClinicReviews(
            @PathVariable UUID clinicId,
            org.springframework.data.domain.Pageable pageable) {
        ReviewSummaryResponse response = reviewService.getClinicReviews(clinicId, pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }
}
