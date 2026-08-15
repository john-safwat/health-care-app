package com.elevate.health_care.features.review.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.review.dto.CreateReviewRequest;
import com.elevate.health_care.features.review.dto.ReviewResponse;
import com.elevate.health_care.features.review.service.ReviewService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Patient self-service review submission and history endpoints.
 * Gated to {@code PATIENT} role. Mapped at {@code /v1/patients/me/reviews}.
 */
@RestController
@RequestMapping("/v1/patients/me/reviews")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PATIENT')")
public class PatientReviewController {

    private final ReviewService reviewService;

    @PostMapping
    public ResponseEntity<BaseResponseBody<ReviewResponse>> submitReview(
            @AuthenticationPrincipal AppUser user,
            @Valid @RequestBody CreateReviewRequest request) {
        ReviewResponse response = reviewService.createReview(user.getId(), request);
        return ResponseEntity
                .created(URI.create("/api/v1/patients/me/reviews/" + response.id()))
                .body(BaseResponseBody.success(response, "Review submitted successfully", HttpStatus.CREATED));
    }

    @GetMapping
    public ResponseEntity<BaseResponseBody<org.springframework.data.domain.Page<ReviewResponse>>> listMyReviews(
            @AuthenticationPrincipal AppUser user,
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<ReviewResponse> response = reviewService.listMyReviews(user.getId(), pageable);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(response, "OK", HttpStatus.OK));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<BaseResponseBody<Void>> deleteReview(
            @AuthenticationPrincipal AppUser user,
            @PathVariable UUID id) {
        reviewService.deleteReview(user.getId(), id);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(null, "Review deleted successfully", HttpStatus.OK));
    }
}
