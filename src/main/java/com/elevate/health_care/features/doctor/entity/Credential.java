package com.elevate.health_care.features.doctor.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * A professional credential held by a {@link DoctorProfile} (e.g. "MD — Cairo University, 2012").
 * Owns the {@code doctor_profile_id} foreign key and is the owning side of the
 * {@link DoctorProfile#getCredentials()} {@code @OneToMany(mappedBy="doctor")} association.
 *
 * <p>Identity equality is by database {@code id} only (CLAUDE.md §5.2).
 */
@Getter
@Setter
@Entity
@Table(name = "doctor_credentials")
public class Credential {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String title;

    private String issuer;

    @jakarta.persistence.Column(name = "\"year\"")
    private Integer year;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_profile_id")
    private DoctorProfile doctor;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Credential other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}