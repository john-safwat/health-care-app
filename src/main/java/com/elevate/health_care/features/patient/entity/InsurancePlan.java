package com.elevate.health_care.features.patient.entity;

import jakarta.persistence.Embeddable;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/**
 * Insurance coverage embedded into {@link PatientProfile}. {@link Embeddable} so its columns
 * live on the {@code patient_profiles} table rather than a separate table. Scaffolded for a
 * future profile-completion flow; not populated at registration.
 */
@Getter
@Setter
@Embeddable
public class InsurancePlan {

    private String providerName;
    private String policyNumber;
    private String groupNumber;
    private LocalDate validUntil;
}