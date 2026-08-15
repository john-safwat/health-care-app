package com.elevate.health_care.features.clinic.entity;

import com.elevate.health_care.common.base.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Clinic aggregate root. Holds facilities, photos, specialties, working hours, and approval status.
 * Identity equality is by database {@code id} only (CLAUDE.md §5.2).
 */
@Getter
@Setter
@Entity
@Table(name = "clinics")
@NoArgsConstructor
public class Clinic extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", nullable = false)
    private String name;

    @Embedded
    private Address address;

    @Column(name = "phone")
    private String phone;

    @ElementCollection
    @CollectionTable(name = "clinic_facilities", joinColumns = @JoinColumn(name = "clinic_id"))
    @Column(name = "facility")
    private List<String> facilities = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "clinic_photos", joinColumns = @JoinColumn(name = "clinic_id"))
    @Column(name = "photo_url")
    private List<String> photos = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "clinic_specialties", joinColumns = @JoinColumn(name = "clinic_id"))
    @Column(name = "specialties")
    private List<String> specialties = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "clinic_working_hours", joinColumns = @JoinColumn(name = "clinic_id"))
    private List<WorkingHours> workingHours = new ArrayList<>();

    @Column(name = "rating_avg", nullable = false)
    private BigDecimal ratingAvg = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false)
    private ApprovalStatus approvalStatus = ApprovalStatus.PENDING;

    @Column(name = "timezone", nullable = false)
    private String timezone = "UTC";

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Clinic other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
