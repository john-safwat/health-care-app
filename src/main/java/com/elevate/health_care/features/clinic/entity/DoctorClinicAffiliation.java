package com.elevate.health_care.features.clinic.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Doctor-Clinic affiliation entity tracking the invitation lifecycle and active roster state.
 * References {@code doctorId} and {@code clinicId} by UUID rather than importing cross-feature
 * JPA entities directly (CLAUDE.md §1).
 */
@Getter
@Setter
@Entity
@Table(name = "doctor_clinic_affiliations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_doctor_clinic", columnNames = {"doctor_id", "clinic_id"})
})
@NoArgsConstructor
public class DoctorClinicAffiliation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "doctor_id", nullable = false)
    private UUID doctorId;

    @Column(name = "clinic_id", nullable = false)
    private UUID clinicId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AffiliationStatus status = AffiliationStatus.INVITED;

    @Column(name = "invited_at", nullable = false)
    private Instant invitedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DoctorClinicAffiliation other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
