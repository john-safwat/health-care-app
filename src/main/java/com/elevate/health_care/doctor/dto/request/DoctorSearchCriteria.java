package com.elevate.health_care.doctor.dto.request;

import com.elevate.health_care.common.enums.Gender;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Search/filter criteria for {@code GET /v1/doctors} (V1 scope: specialty,
 * price range, gender, and excluding on-leave doctors — rating, language,
 * insurance and location/distance filters are deferred).
 */
public record DoctorSearchCriteria(
        UUID specialtyId,
        Gender gender,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        boolean excludeOnLeave
) {}
