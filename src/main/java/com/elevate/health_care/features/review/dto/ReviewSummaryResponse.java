package com.elevate.health_care.features.review.dto;

import java.util.List;

public record ReviewSummaryResponse(
        double averageRating,
        long totalReviews,
        List<ReviewResponse> reviews
) {}
