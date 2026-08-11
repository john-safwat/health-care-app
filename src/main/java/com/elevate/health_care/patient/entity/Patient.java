package com.elevate.health_care.patient.entity;

import com.elevate.health_care.auth.entity.AppUser;
import com.elevate.health_care.common.base.BaseEntity;
import com.elevate.health_care.patient.crypto.MedicalHistoryAttributeConverter;
import com.elevate.health_care.patient.enums.Gender;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * The patient profile — extra data on top of the account-level {@link AppUser}
 * (email/password/name/phone/roles). Exactly one profile per {@code PATIENT}
 * account (1-to-1 with {@link AppUser}); a row is created automatically right
 * after signup and filled in by the owner over time.
 *
 * <p>{@code medicalHistory} is encrypted at rest via
 * {@link MedicalHistoryAttributeConverter} ({@code CLAUDE.md} §11 / PRD) — the
 * column stores AES-GCM ciphertext, the entity attribute reads plaintext.
 *
 * <p>The has-many relationship to {@code Dependent} (its own feature, later) is
 * anticipated here but not modelled yet — no {@code dependent} table exists and
 * none is created by this feature.
 */
@Getter
@Setter
@Entity
@Table(name = "patient")
public class Patient extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private AppUser user;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender")
    private Gender gender;

    @Column(name = "address")
    private String address;

    @Column(name = "insurance_provider")
    private String insuranceProvider;

    @Column(name = "policy_number")
    private String policyNumber;

    @Convert(converter = MedicalHistoryAttributeConverter.class)
    @Column(name = "medical_history", columnDefinition = "text")
    private String medicalHistory;
}
