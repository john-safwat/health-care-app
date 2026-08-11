package com.elevate.health_care.patient.service;

import com.elevate.health_care.auth.entity.AppUser;
import com.elevate.health_care.patient.dto.request.UpdatePatientRequest;
import com.elevate.health_care.patient.dto.response.PatientResponse;

/**
 * Patient-profile operations. All read/write methods operate on the
 * authenticated caller's own profile only — the user is taken from the
 * {@code SecurityContext}, never from the request body/path, so a {@code PATIENT}
 * can never read or modify another user's profile regardless of any id in the
 * URL or payload ({@code CLAUDE.md} §11).
 */
public interface PatientService {

    /**
     * Creates the empty 1-to-1 profile for a freshly registered {@code PATIENT}
     * account (called by the auth feature right after signup). Transactional —
     * if this fails, the signup rolls back too.
     */
    void createEmptyProfile(AppUser user);

    PatientResponse getMyProfile();

    PatientResponse updateMyProfile(UpdatePatientRequest request);
}
