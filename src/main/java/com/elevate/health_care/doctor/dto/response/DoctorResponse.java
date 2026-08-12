package com.elevate.health_care.doctor.dto.response;

import com.elevate.health_care.common.enums.Gender;
import com.elevate.health_care.specialty.dto.response.SpecialtyResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * The doctor's full professional profile, joined with the account-level basics
 * from {@code AppUser} (name/email/phone). Returned by the self-only
 * {@code GET/PUT /v1/doctors/me} and the public {@code GET /v1/doctors/{id}}.
 * Professional data is public-read by design (unlike patient private data).
 */
public record DoctorResponse(
        UUID id,
        UUID userId,
        String name,
        String email,
        String phone,
        String bio,
        String certifications,
        Integer yearsOfExperience,
        BigDecimal consultationPrice,
        Gender gender,
        boolean onLeave,
        List<SpecialtyResponse> specialties,
        List<AvailabilitySlotResponse> availability
) {}
