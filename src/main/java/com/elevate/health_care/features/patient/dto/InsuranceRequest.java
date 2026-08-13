package com.elevate.health_care.features.patient.dto;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Write shape of {@link com.elevate.health_care.features.patient.entity.InsurancePlan}, embedded
 * in {@link PatientProfileUpdateRequest}. All fields optional — a patient may submit a partial
 * insurance record.
 */
public record InsuranceRequest(
        @Size(max = 200)
        String providerName,

        @Size(max = 100)
        String policyNumber,

        @Size(max = 100)
        String groupNumber,

        LocalDate validUntil) {
}
