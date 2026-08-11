package com.elevate.health_care.patient.dto.response;

import com.elevate.health_care.patient.enums.Gender;
import java.time.LocalDate;
import java.util.UUID;

/**
 * The authenticated patient's own profile, joined with the account-level basics
 * from {@code AppUser} (name/email/phone). {@code medicalHistory} is returned to
 * its owner in plaintext (the entity converter decrypts it on read).
 */
public record PatientResponse(
        UUID id,
        UUID userId,
        String name,
        String email,
        String phone,
        LocalDate dateOfBirth,
        Gender gender,
        String address,
        String insuranceProvider,
        String policyNumber,
        String medicalHistory
) {}
