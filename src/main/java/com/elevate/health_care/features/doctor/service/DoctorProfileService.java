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

    void createProfile(com.elevate.health_care.features.auth.enitity.AppUser user, com.elevate.health_care.features.auth.dto.RegisterDoctorRequest request);

    DoctorProfileResponse getDoctorProfileById(UUID doctorId);

    java.util.Map<UUID, DoctorProfileResponse> getDoctorProfilesByIds(java.util.Collection<UUID> doctorIds);

    long countDoctors();

    org.springframework.data.domain.Page<com.elevate.health_care.features.availability.dto.DoctorSearchResult> searchDoctors(
            com.elevate.health_care.features.availability.dto.DoctorSearchCriteria criteria,
            org.springframework.data.domain.Pageable pageable);
}
