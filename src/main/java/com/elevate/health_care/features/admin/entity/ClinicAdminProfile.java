package com.elevate.health_care.features.admin.entity;

import com.elevate.health_care.features.auth.enitity.AppUser;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Administrator scoped to a single clinic. Shares its primary key with {@link AppUser} via
 * {@link MapsId} (see {@link com.elevate.health_care.features.patient.entity.PatientProfile} for
 * the shared-id pattern).
 *
 * <p>{@link #clinicId} is a plain nullable UUID column today (there is no {@code Clinic}
 * entity yet) — once a {@code clinics} table exists this becomes a real foreign key. It is
 * intentionally not set at registration; a platform Admin assigns the clinic during provisioning.
 *
 * <p>Identity equality is by database {@code id} only (CLAUDE.md §5.2).
 */
@Getter
@Setter
@Entity
@Table(name = "clinic_admin_profiles")
public class ClinicAdminProfile {

    @Id
    private UUID id; // same as AppUser.id via @MapsId

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private AppUser user;

    private String permissionsLevel;

    // TODO: convert to a @ManyToOne FK once the clinics table/aggregate is introduced.
    private UUID clinicId;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ClinicAdminProfile other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}