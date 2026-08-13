package com.elevate.health_care.features.patient.dto;

import com.elevate.health_care.features.patient.entity.DependentRelationship;
import java.time.LocalDate;
import java.util.UUID;

/** Read shape of {@link com.elevate.health_care.features.patient.entity.Dependent}. */
public record DependentResponse(
        UUID id,
        String name,
        LocalDate dob,
        DependentRelationship relationship) {
}
