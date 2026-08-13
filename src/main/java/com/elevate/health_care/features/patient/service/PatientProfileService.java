package com.elevate.health_care.features.patient.service;

import com.elevate.health_care.features.patient.controller.PatientProfileController;
import com.elevate.health_care.features.patient.dto.DependentRequest;
import com.elevate.health_care.features.patient.dto.DependentResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileUpdateRequest;
import java.util.UUID;

/**
 * Self-service patient-profile business logic. An interface (CLAUDE.md §6, Dependency
 * Inversion) so {@link PatientProfileController} depends on this abstraction rather than
 * {@link PatientProfileServiceImpl} directly.
 */
public interface PatientProfileService {

    PatientProfileResponse getMyProfile(UUID patientId);

    PatientProfileResponse updateMyProfile(UUID patientId, PatientProfileUpdateRequest request);

    DependentResponse addDependent(UUID patientId, DependentRequest request);

    DependentResponse updateDependent(UUID patientId, UUID dependentId, DependentRequest request);

    void removeDependent(UUID patientId, UUID dependentId);
}
