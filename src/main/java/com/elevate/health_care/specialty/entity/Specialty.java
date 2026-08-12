package com.elevate.health_care.specialty.entity;

import com.elevate.health_care.common.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Reference data for doctor search/filtering — the medical specialities a
 * doctor can belong to (many-to-many via {@code doctor_specialty}). Seeded by
 * {@code V3__create_doctor_tables.sql}; the search endpoint filters doctors by
 * {@code specialtyId}.
 */
@Getter
@Setter
@Entity
@Table(name = "specialty")
public class Specialty extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", nullable = false, unique = true)
    private String name;
}
