package com.elevate.health_care.features.patient.entity;

import com.elevate.health_care.features.auth.enitity.AppUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Patient aggregate root. Shares its primary key with {@link AppUser} via {@link MapsId}
 * (the {@code user_id} foreign key column is also the {@code @Id}), so a patient is created
 * by first persisting the {@link AppUser} account, then setting that account as
 * {@link #user} and saving the profile — {@link MapsId} copies {@code AppUser.id} into
 * {@link #id} at flush time (see {@code AuthService#registerPatient}).
 *
 * <p>{@code insurance} and {@code dependents} are scaffolded for future profile-completion
 * flows; registration only populates {@link #dob} and {@link #allergies}, so both stay
 * {@code null} on a freshly registered patient.
 *
 * <p>Identity equality is by database {@code id} only (CLAUDE.md §5.2): a {@code @Data}-style
 * {@code equals}/{@code hashCode} over every field would touch the lazy {@code user} /
 * {@code dependents} associations and trigger {@code LazyInitializationException} plus leak
 * PHI into {@code toString}.
 */
@Getter
@Setter
@Entity
@Table(name = "patient_profiles")
public class PatientProfile {

    @Id
    private UUID id; // same as AppUser.id via @MapsId

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private AppUser user;

    private LocalDate dob;

    @ElementCollection
    @jakarta.persistence.CollectionTable(name = "patient_profiles_allergies", joinColumns = @JoinColumn(name = "patient_profile_user_id"))
    @jakarta.persistence.Column(name = "allergies")
    private List<String> allergies;

    @jakarta.persistence.Embedded
    private InsurancePlan insurance;

    @OneToMany(mappedBy = "patient", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Dependent> dependents;

    /**
     * Adds a dependent and keeps both sides of the bidirectional association in sync
     * (CLAUDE.md §5.2) — never call {@code dependent.setPatient(...)} directly.
     */
    public void addDependent(Dependent dependent) {
        if (dependents == null) {
            dependents = new ArrayList<>();
        }
        dependents.add(dependent);
        dependent.setPatient(this);
    }

    /**
     * Removes a dependent and clears the back-reference; {@code orphanRemoval = true} on
     * {@link #dependents} deletes the row on flush.
     */
    public void removeDependent(Dependent dependent) {
        if (dependents != null) {
            dependents.remove(dependent);
        }
        dependent.setPatient(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PatientProfile other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}