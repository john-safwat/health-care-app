package com.elevate.health_care.features.payment.dto;

import com.elevate.health_care.features.payment.entity.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CheckoutRequest(
        @NotNull UUID reservationId,
        @NotNull PaymentMethod paymentMethod
) {}
