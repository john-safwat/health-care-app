package com.elevate.health_care.features.doctor.service;

import com.elevate.health_care.features.doctor.controller.DoctorProfileController;
import com.elevate.health_care.features.doctor.dto.CredentialRequest;
import com.elevate.health_care.features.doctor.dto.CredentialResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileUpdateRequest;
import java.util.UUID;

/**
 * Self-service doctor-profile business logic. An interface (CLAUDE.md §6, Dependency Inversion)
 * so {@link DoctorProfileController} depends on this abstraction rather than
 * {@link DoctorProfileServiceImpl} directly.
 */
public interface DoctorProfileService {

    DoctorProfileResponse getMyProfile(UUID doctorId);

    DoctorProfileResponse updateMyProfile(UUID doctorId, DoctorProfileUpdateRequest request);

    CredentialResponse addCredential(UUID doctorId, CredentialRequest request);

    void removeCredential(UUID doctorId, UUID credentialId);
}
