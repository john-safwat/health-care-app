package com.elevate.health_care.features.admin.dto;

import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import java.math.BigDecimal;
import java.util.Map;

public record DashboardStatsResponse(
        long totalPatients,
        long totalDoctors,
        long totalClinics,
        long pendingClinics,
        long totalReservations,
        long totalReviews,
        BigDecimal totalRevenue,
        Map<ReservationStatus, Long> reservationsByStatus
) {}
