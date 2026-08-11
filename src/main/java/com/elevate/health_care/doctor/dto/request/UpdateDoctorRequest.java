package com.elevate.health_care.doctor.dto.request;

import com.elevate.health_care.common.enums.Gender;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Full-replace payload for {@code PUT /v1/doctors/me}. {@code PUT} semantics:
 * omitted fields are cleared/null (same documented warning as the patient
 * profile) — consumers must send every field they want to keep. All fields are
 * optional. {@code specialtyIds} omitted/null clears the doctor's specialties;
 * {@code onLeave} omitted/null resets to {@code false}.
 */
public record UpdateDoctorRequest(
        @Size(max = 2000) String bio,
        @Size(max = 2000) String certifications,
        @Min(0) Integer yearsOfExperience,
        @DecimalMin(value = "0.00") @Digits(integer = 8, fraction = 2) BigDecimal consultationPrice,
        Gender gender,
        Boolean onLeave,
        List<UUID> specialtyIds
) {}
