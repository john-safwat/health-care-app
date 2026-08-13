package com.elevate.health_care.features.doctor.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.doctor.dto.CredentialRequest;
import com.elevate.health_care.features.doctor.dto.CredentialResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileResponse;
import com.elevate.health_care.features.doctor.dto.DoctorProfileUpdateRequest;
import com.elevate.health_care.features.doctor.entity.Credential;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import com.elevate.health_care.features.doctor.mapper.DoctorProfileMapper;
import com.elevate.health_care.features.doctor.repository.DoctorProfileRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link DoctorProfileService} implementation. Credentials are managed by loading the
 * {@link DoctorProfile} aggregate root, mutating its in-memory {@code credentials} collection via
 * the {@code add}/{@code removeCredential} helpers (CLAUDE.md §5.2), and saving the root — this
 * both enforces that a doctor can only reach their own credentials (no separate
 * {@code CredentialRepository}, so there is no id to look up cross-doctor) and relies on the
 * entity's {@code cascade = ALL, orphanRemoval = true} to persist the change.
 */
@Service
@RequiredArgsConstructor
public class DoctorProfileServiceImpl implements DoctorProfileService {

    private final DoctorProfileRepository doctorProfileRepository;
    private final DoctorProfileMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public DoctorProfileResponse getMyProfile(UUID doctorId) {
        return mapper.toResponse(findProfile(doctorId));
    }

    @Override
    @Transactional
    public DoctorProfileResponse updateMyProfile(UUID doctorId, DoctorProfileUpdateRequest request) {
        DoctorProfile profile = findProfile(doctorId);
        mapper.applyUpdate(profile, request);
        return mapper.toResponse(profile);
    }

    @Override
    @Transactional
    public CredentialResponse addCredential(UUID doctorId, CredentialRequest request) {
        DoctorProfile profile = findProfile(doctorId);
        Credential credential = mapper.toCredentialEntity(request);
        profile.addCredential(credential);
        doctorProfileRepository.save(profile);
        return mapper.toCredentialResponse(credential);
    }

    @Override
    @Transactional
    public void removeCredential(UUID doctorId, UUID credentialId) {
        DoctorProfile profile = findProfile(doctorId);
        List<Credential> credentials = profile.getCredentials();
        Credential credential = credentials == null
                ? null
                : credentials.stream().filter(c -> c.getId().equals(credentialId)).findFirst().orElse(null);
        if (credential == null) {
            throw new EntityNotFoundException();
        }
        profile.removeCredential(credential);
        doctorProfileRepository.save(profile);
    }

    private DoctorProfile findProfile(UUID doctorId) {
        return doctorProfileRepository.findById(doctorId).orElseThrow(EntityNotFoundException::new);
    }
}
