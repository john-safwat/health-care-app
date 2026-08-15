package com.elevate.health_care.features.patient.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.patient.dto.DependentRequest;
import com.elevate.health_care.features.patient.dto.DependentResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileResponse;
import com.elevate.health_care.features.patient.dto.PatientProfileUpdateRequest;
import com.elevate.health_care.features.patient.entity.Dependent;
import com.elevate.health_care.features.patient.entity.PatientProfile;
import com.elevate.health_care.features.patient.mapper.PatientProfileMapper;
import com.elevate.health_care.features.patient.repository.PatientProfileRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link PatientProfileService} implementation. Dependents are managed by loading the
 * {@link PatientProfile} aggregate root, mutating its in-memory {@code dependents} collection via
 * the {@code add}/{@code removeDependent} helpers (CLAUDE.md §5.2), and saving the root — this
 * both enforces that a patient can only reach their own dependents (no separate
 * {@code DependentRepository}, so there is no id to look up cross-patient) and relies on the
 * entity's {@code cascade = ALL, orphanRemoval = true} to persist the change.
 */
@Service
@RequiredArgsConstructor
public class PatientProfileServiceImpl implements PatientProfileService {

    private final PatientProfileRepository patientProfileRepository;
    private final PatientProfileMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public PatientProfileResponse getMyProfile(UUID patientId) {
        return mapper.toResponse(findProfile(patientId));
    }

    @Override
    @Transactional
    public PatientProfileResponse updateMyProfile(UUID patientId, PatientProfileUpdateRequest request) {
        PatientProfile profile = findProfile(patientId);
        mapper.applyUpdate(profile, request);
        return mapper.toResponse(profile);
    }

    @Override
    @Transactional
    public DependentResponse addDependent(UUID patientId, DependentRequest request) {
        PatientProfile profile = findProfile(patientId);
        Dependent dependent = mapper.toDependentEntity(request);
        profile.addDependent(dependent);
        patientProfileRepository.save(profile);
        return mapper.toDependentResponse(dependent);
    }

    @Override
    @Transactional
    public DependentResponse updateDependent(UUID patientId, UUID dependentId, DependentRequest request) {
        PatientProfile profile = findProfile(patientId);
        Dependent dependent = findDependent(profile, dependentId);
        mapper.applyDependentUpdate(dependent, request);
        return mapper.toDependentResponse(dependent);
    }

    @Override
    @Transactional
    public void removeDependent(UUID patientId, UUID dependentId) {
        PatientProfile profile = findProfile(patientId);
        Dependent dependent = findDependent(profile, dependentId);
        profile.removeDependent(dependent);
        patientProfileRepository.save(profile);
    }

    private PatientProfile findProfile(UUID patientId) {
        return patientProfileRepository.findById(patientId).orElseThrow(EntityNotFoundException::new);
    }

    private Dependent findDependent(PatientProfile profile, UUID dependentId) {
        List<Dependent> dependents = profile.getDependents();
        if (dependents == null) {
            throw new EntityNotFoundException();
        }
        return dependents.stream()
                .filter(d -> d.getId().equals(dependentId))
                .findFirst()
                .orElseThrow(EntityNotFoundException::new);
    }

    @Override
    @Transactional
    public void createProfile(com.elevate.health_care.features.auth.enitity.AppUser user, com.elevate.health_care.features.auth.dto.RegisterPatientRequest request) {
        PatientProfile profile = new PatientProfile();
        profile.setUser(user);
        profile.setDob(request.dob());
        profile.setAllergies(request.allergies());
        patientProfileRepository.save(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public PatientProfileResponse getPatientProfileById(UUID patientId) {
        return mapper.toResponse(findProfile(patientId));
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Map<UUID, PatientProfileResponse> getPatientProfilesByIds(java.util.Collection<UUID> patientIds) {
        if (patientIds == null || patientIds.isEmpty()) {
            return java.util.Map.of();
        }
        return patientProfileRepository.findAllById(patientIds).stream()
                .map(mapper::toResponse)
                .collect(java.util.stream.Collectors.toMap(PatientProfileResponse::id, p -> p));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isDependentOwnedByPatient(UUID patientId, UUID dependentId) {
        if (dependentId == null) {
            return false;
        }
        return patientProfileRepository.findById(patientId)
                .map(PatientProfile::getDependents)
                .filter(java.util.Objects::nonNull)
                .map(deps -> deps.stream().anyMatch(d -> dependentId.equals(d.getId())))
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public long countPatients() {
        return patientProfileRepository.count();
    }
}
