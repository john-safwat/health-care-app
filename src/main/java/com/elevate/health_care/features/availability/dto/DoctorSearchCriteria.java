package com.elevate.health_care.features.availability.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DoctorSearchCriteria(
        String query,
        String specialty,
        UUID clinicId,
        String city,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        LocalDate availableDate
) {}
