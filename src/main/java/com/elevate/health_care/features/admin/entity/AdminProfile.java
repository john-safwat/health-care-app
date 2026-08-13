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
 * Platform-wide administrator — distinct from {@link ClinicAdminProfile}, which is scoped to
 * one clinic. Shares its primary key with {@link AppUser} via {@link MapsId} (see
 * {@link com.elevate.health_care.features.patient.entity.PatientProfile} for the shared-id pattern).
 *
 * <p>Identity equality is by database {@code id} only (CLAUDE.md §5.2).
 */
@Getter
@Setter
@Entity
@Table(name = "admin_profiles")
public class AdminProfile {

    @Id
    private UUID id; // same as AppUser.id via @MapsId

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private AppUser user;

    private String department;

    private String permissionsLevel;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminProfile other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}