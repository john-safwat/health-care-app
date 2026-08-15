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
    @org.springframework.cache.annotation.Cacheable(cacheNames = com.elevate.health_care.common.config.CacheConfig.CACHE_DOCTOR_PROFILE, key = "#doctorId")
    public DoctorProfileResponse getMyProfile(UUID doctorId) {
        return mapper.toResponse(findProfile(doctorId));
    }

    @Override
    @Transactional
    @org.springframework.cache.annotation.CacheEvict(cacheNames = com.elevate.health_care.common.config.CacheConfig.CACHE_DOCTOR_PROFILE, key = "#doctorId")
    public DoctorProfileResponse updateMyProfile(UUID doctorId, DoctorProfileUpdateRequest request) {
        DoctorProfile profile = findProfile(doctorId);
        mapper.applyUpdate(profile, request);
        return mapper.toResponse(profile);
    }

    @Override
    @Transactional
    @org.springframework.cache.annotation.CacheEvict(cacheNames = com.elevate.health_care.common.config.CacheConfig.CACHE_DOCTOR_PROFILE, key = "#doctorId")
    public CredentialResponse addCredential(UUID doctorId, CredentialRequest request) {
        DoctorProfile profile = findProfile(doctorId);
        Credential credential = mapper.toCredentialEntity(request);
        profile.addCredential(credential);
        doctorProfileRepository.save(profile);
        return mapper.toCredentialResponse(credential);
    }

    @Override
    @Transactional
    @org.springframework.cache.annotation.CacheEvict(cacheNames = com.elevate.health_care.common.config.CacheConfig.CACHE_DOCTOR_PROFILE, key = "#doctorId")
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

    @Override
    @Transactional
    public void createProfile(com.elevate.health_care.features.auth.enitity.AppUser user, com.elevate.health_care.features.auth.dto.RegisterDoctorRequest request) {
        DoctorProfile profile = new DoctorProfile();
        profile.setUser(user);
        profile.setBio(request.bio());
        profile.setSpecialties(request.specialties());
        profile.setPricePerVisit(request.pricePerVisit());
        List<Credential> credentials = request.credentials().stream()
                .map(input -> {
                    Credential credential = new Credential();
                    credential.setTitle(input.title());
                    credential.setIssuer(input.issuer());
                    credential.setYear(input.year());
                    credential.setDoctor(profile);
                    return credential;
                })
                .toList();
        profile.setCredentials(credentials);
        doctorProfileRepository.save(profile);
    }

    @Override
    @Transactional(readOnly = true)
    @org.springframework.cache.annotation.Cacheable(cacheNames = com.elevate.health_care.common.config.CacheConfig.CACHE_DOCTOR_PROFILE, key = "#doctorId")
    public DoctorProfileResponse getDoctorProfileById(UUID doctorId) {
        return mapper.toResponse(findProfile(doctorId));
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Map<UUID, DoctorProfileResponse> getDoctorProfilesByIds(java.util.Collection<UUID> doctorIds) {
        if (doctorIds == null || doctorIds.isEmpty()) {
            return java.util.Map.of();
        }
        return doctorProfileRepository.findAllById(doctorIds).stream()
                .map(mapper::toResponse)
                .collect(java.util.stream.Collectors.toMap(DoctorProfileResponse::id, d -> d));
    }

    @Override
    @Transactional(readOnly = true)
    public long countDoctors() {
        return doctorProfileRepository.count();
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<com.elevate.health_care.features.availability.dto.DoctorSearchResult> searchDoctors(
            com.elevate.health_care.features.availability.dto.DoctorSearchCriteria criteria,
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.jpa.domain.Specification<DoctorProfile> spec =
                com.elevate.health_care.features.availability.specification.DoctorSearchSpecification.withCriteria(criteria);

        org.springframework.data.domain.Page<DoctorProfile> page = doctorProfileRepository.findAll(spec, pageable);

        return page.map(doctor -> {
            String name = (doctor.getUser() != null) ? doctor.getUser().getName() : "";
            String email = (doctor.getUser() != null) ? doctor.getUser().getEmail() : "";
            String phone = (doctor.getUser() != null) ? doctor.getUser().getPhone() : "";
            List<String> specs = doctor.getSpecialties() != null ? doctor.getSpecialties() : List.of();

            return new com.elevate.health_care.features.availability.dto.DoctorSearchResult(
                    doctor.getId(),
                    name,
                    email,
                    phone,
                    doctor.getBio(),
                    specs,
                    doctor.getPricePerVisit(),
                    List.of()
            );
        });
    }
}
