package com.elevate.health_care.features.payment.dto;

import jakarta.validation.constraints.Size;

public record RefundRequest(
        @Size(max = 500) String reason
) {}
