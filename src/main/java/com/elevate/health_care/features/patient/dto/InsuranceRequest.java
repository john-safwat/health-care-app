package com.elevate.health_care.features.patient.dto;

import java.time.LocalDate;

/**
 * Write shape of {@link com.elevate.health_care.features.patient.entity.InsurancePlan}, embedded
 * in {@link PatientProfileUpdateRequest}. All fields optional — a patient may submit a partial
 * insurance record.
 */
public record InsuranceRequest(
        String providerName,
        String policyNumber,
        String groupNumber,
        LocalDate validUntil) {
}
