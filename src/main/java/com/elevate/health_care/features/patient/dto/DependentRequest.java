package com.elevate.health_care.features.patient.dto;

import com.elevate.health_care.features.patient.entity.DependentRelationship;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Create/update payload for a patient's {@link com.elevate.health_care.features.patient.entity.Dependent}. */
public record DependentRequest(
        @NotBlank
        @Size(max = 100)
        String name,

        @NotNull
        @Past
        LocalDate dob,

        @NotNull
        DependentRelationship relationship) {
}
