package com.elevate.health_care.features.patient.dto;

import java.time.LocalDate;

/**
 * Read shape of {@link com.elevate.health_care.features.patient.entity.InsurancePlan}. All
 * fields are nullable — a patient may not have completed insurance details.
 */
public record InsuranceResponse(
        String providerName,
        String policyNumber,
        String groupNumber,
        LocalDate validUntil) {
}
