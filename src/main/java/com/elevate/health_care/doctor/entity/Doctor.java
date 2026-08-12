package com.elevate.health_care.doctor.entity;

import com.elevate.health_care.auth.entity.AppUser;
import com.elevate.health_care.common.base.BaseEntity;
import com.elevate.health_care.common.enums.Gender;
import com.elevate.health_care.specialty.entity.Specialty;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * The doctor profile — extra data on top of the account-level {@link AppUser}
 * for a user with the {@code DOCTOR} role (1-to-1 with {@link AppUser}).
 *
 * <p>Unlike {@code Patient}, a {@code Doctor} row is <b>not</b> auto-created at
 * signup (self-signup is {@code PATIENT}-only and there is no admin flow for
 * DOCTOR accounts yet). The row is created by the doctor themself via
 * {@code PUT /v1/doctors/me} (upsert), which requires the authenticated caller
 * to hold the {@code DOCTOR} role.
 *
 * <p>The professional profile is <b>public read</b> by design — the search /
 * browse endpoints expose it to any authenticated user (unlike a patient's
 * private medical data). {@code onLeave} marks the doctor as unavailable;
 * search results exclude on-leave doctors by default.
 *
 * <p>{@code availability} is the doctor's weekly recurring schedule
 * ({@link DoctorAvailability}), owned by this entity (cascade + orphan removal
 * so a full-replace PUT of the schedule stays in one place). The many-to-many
 * {@code specialties} link to {@link Specialty}.
 */
@Getter
@Setter
@Entity
@Table(name = "doctor")
public class Doctor extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private AppUser user;

    @Column(name = "bio", columnDefinition = "text")
    private String bio;

    @Column(name = "certifications", columnDefinition = "text")
    private String certifications;

    @Column(name = "years_of_experience")
    private Integer yearsOfExperience;

    @Column(name = "consultation_price", precision = 10, scale = 2)
    private BigDecimal consultationPrice;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender")
    private Gender gender;

    @Column(name = "on_leave", nullable = false)
    private boolean onLeave;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "doctor_specialty",
            joinColumns = @JoinColumn(name = "doctor_id"),
            inverseJoinColumns = @JoinColumn(name = "specialty_id"))
    private Set<Specialty> specialties = new HashSet<>();

    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DoctorAvailability> availability = new ArrayList<>();
}
