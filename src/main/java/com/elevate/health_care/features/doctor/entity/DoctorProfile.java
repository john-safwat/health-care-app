package com.elevate.health_care.features.doctor.entity;

import com.elevate.health_care.features.auth.enitity.AppUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Doctor aggregate root. Shares its primary key with {@link AppUser} via {@link MapsId}
 * (see {@link com.elevate.health_care.features.patient.entity.PatientProfile} for the shared-id
 * pattern). {@link #credentials} is the owning side of the
 * {@link Credential#getDoctor()} {@code @OneToMany(mappedBy="doctor")} bidirectional association.
 *
 * <p>Identity equality is by database {@code id} only (CLAUDE.md §5.2).
 */
@Getter
@Setter
@Entity
@Table(name = "doctor_profiles")
public class DoctorProfile {

    @Id
    private UUID id; // same as AppUser.id via @MapsId

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Lob
    private String bio;

    @ElementCollection
    @jakarta.persistence.CollectionTable(name = "doctor_profiles_specialties", joinColumns = @JoinColumn(name = "doctor_profile_user_id"))
    @jakarta.persistence.Column(name = "specialties")
    private List<String> specialties;

    private BigDecimal pricePerVisit;

    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Credential> credentials;

    /**
     * Adds a credential and keeps both sides of the bidirectional association in sync
     * (CLAUDE.md §5.2) — never call {@code credential.setDoctor(...)} directly.
     */
    public void addCredential(Credential credential) {
        if (credentials == null) {
            credentials = new ArrayList<>();
        }
        credentials.add(credential);
        credential.setDoctor(this);
    }

    /**
     * Removes a credential and clears the back-reference; {@code orphanRemoval = true} on
     * {@link #credentials} deletes the row on flush.
     */
    public void removeCredential(Credential credential) {
        if (credentials != null) {
            credentials.remove(credential);
        }
        credential.setDoctor(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DoctorProfile other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}