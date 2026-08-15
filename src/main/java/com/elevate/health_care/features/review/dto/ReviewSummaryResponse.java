package com.elevate.health_care.features.review.dto;

import org.springframework.data.domain.Page;

public record ReviewSummaryResponse(
        double averageRating,
        long totalReviews,
        Page<ReviewResponse> reviews
) {}
