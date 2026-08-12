package com.elevate.health_care.doctor.dto.response;

import com.elevate.health_care.common.enums.Gender;
import com.elevate.health_care.specialty.dto.response.SpecialtyResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Lightweight doctor row for the paginated search listing
 * ({@code GET /v1/doctors}). Omits availability (heavy) and contact details;
 * carries what a patient needs to shortlist and open the full profile.
 */
public record DoctorSummaryResponse(
        UUID id,
        String name,
        Gender gender,
        Integer yearsOfExperience,
        BigDecimal consultationPrice,
        boolean onLeave,
        List<SpecialtyResponse> specialties
) {}
