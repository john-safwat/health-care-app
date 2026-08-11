package com.elevate.health_care.patient.dto.request;

import com.elevate.health_care.patient.enums.Gender;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Full-replace payload for {@code PUT /v1/patients/me}. Omitted fields are set
 * to {@code null} on the profile (PUT semantics). {@code medicalHistory} is
 * plaintext on the wire and is encrypted at rest by the entity's converter.
 */
public record UpdatePatientRequest(
        @Past LocalDate dateOfBirth,
        Gender gender,
        @Size(max = 255) String address,
        @Size(max = 255) String insuranceProvider,
        @Size(max = 255) String policyNumber,
        @Size(max = 20000) String medicalHistory
) {}
