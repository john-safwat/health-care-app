package com.elevate.health_care.features.clinic.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.service.ClinicAdminProfileService;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.service.UserDirectoryService;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.dto.CreateClinicRequest;
import com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse;
import com.elevate.health_care.features.clinic.dto.UpdateClinicRequest;
import com.elevate.health_care.features.clinic.entity.AffiliationStatus;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import com.elevate.health_care.features.clinic.entity.Clinic;
import com.elevate.health_care.features.clinic.entity.DoctorClinicAffiliation;
import com.elevate.health_care.features.clinic.mapper.ClinicMapper;
import com.elevate.health_care.features.clinic.repository.ClinicRepository;
import com.elevate.health_care.features.clinic.repository.DoctorClinicAffiliationRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClinicServiceImpl implements ClinicService {

    private final ClinicRepository clinicRepository;
    private final DoctorClinicAffiliationRepository affiliationRepository;
    private final ClinicMapper clinicMapper;
    private final UserDirectoryService userDirectoryService;
    private final ClinicAdminProfileService clinicAdminProfileService;

    @Override
    @Transactional
    public ClinicResponse createClinic(CreateClinicRequest request) {
        Clinic clinic = clinicMapper.toEntity(request);
        clinic.setRatingAvg(BigDecimal.ZERO);
        clinic.setApprovalStatus(ApprovalStatus.PENDING);
        if (clinic.getTimezone() == null || clinic.getTimezone().isBlank()) {
            clinic.setTimezone("UTC");
        }
        Clinic saved = clinicRepository.save(clinic);
        return clinicMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @org.springframework.cache.annotation.Cacheable(cacheNames = com.elevate.health_care.common.config.CacheConfig.CACHE_CLINIC_PROFILE, key = "#id")
    public ClinicResponse getClinicById(UUID id) {
        Clinic clinic = clinicRepository.findById(id)
                .orElseThrow(EntityNotFoundException::new);
        return clinicMapper.toResponse(clinic);
    }

    @Override
    @Transactional
    @org.springframework.cache.annotation.CacheEvict(cacheNames = com.elevate.health_care.common.config.CacheConfig.CACHE_CLINIC_PROFILE, key = "#id")
    public ClinicResponse updateClinic(UUID id, UpdateClinicRequest request, UUID requestingClinicAdminId) {
        Clinic clinic = clinicRepository.findById(id)
                .orElseThrow(EntityNotFoundException::new);

        if (requestingClinicAdminId != null) {
            UUID assignedClinicId = clinicAdminProfileService.getClinicId(requestingClinicAdminId);
            if (!Objects.equals(id, assignedClinicId)) {
                throw new AccessDeniedException("Clinic admin is not assigned to this clinic");
            }
        }

        if (request.name() != null && !request.name().isBlank()) {
            clinic.setName(request.name());
        }
        if (request.address() != null) {
            clinic.setAddress(clinicMapper.toEntity(request.address()));
        }
        if (request.phone() != null) {
            clinic.setPhone(request.phone());
        }
        if (request.facilities() != null) {
            clinic.setFacilities(new ArrayList<>(request.facilities()));
        }
        if (request.photos() != null) {
            clinic.setPhotos(new ArrayList<>(request.photos()));
        }
        if (request.specialties() != null) {
            clinic.setSpecialties(new ArrayList<>(request.specialties()));
        }
        if (request.workingHours() != null) {
            clinic.setWorkingHours(request.workingHours().stream()
                    .map(clinicMapper::toEntity)
                    .toList());
        }
        if (request.timezone() != null && !request.timezone().isBlank()) {
            clinic.setTimezone(request.timezone());
        }

        Clinic updated = clinicRepository.save(clinic);
        return clinicMapper.toResponse(updated);
    }

    @Override
    @Transactional
    public DoctorAffiliationResponse inviteDoctor(UUID clinicId, String doctorEmail) {
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(EntityNotFoundException::new);

        AppUser doctor = userDirectoryService.findUserByEmail(doctorEmail)
                .orElseThrow(EntityNotFoundException::new);

        if (doctor.getRoles() == null || !doctor.getRoles().contains(UserRoles.DOCTOR)) {
            throw new IllegalArgumentException("Target user is not registered as a doctor");
        }

        DoctorClinicAffiliation affiliation = affiliationRepository
                .findByDoctorIdAndClinicId(doctor.getId(), clinic.getId())
                .orElseGet(() -> {
                    DoctorClinicAffiliation newAffiliation = new DoctorClinicAffiliation();
                    newAffiliation.setDoctorId(doctor.getId());
                    newAffiliation.setClinicId(clinic.getId());
                    return newAffiliation;
                });

        if (affiliation.getStatus() == AffiliationStatus.ACTIVE) {
            throw new IllegalStateException("Doctor is already actively affiliated with this clinic");
        }

        affiliation.setStatus(AffiliationStatus.INVITED);
        affiliation.setInvitedAt(Instant.now());
        affiliation.setRespondedAt(null);

        DoctorClinicAffiliation saved = affiliationRepository.save(affiliation);
        return mapAffiliationResponse(saved, doctor, clinic);
    }

    @Override
    @Transactional
    public DoctorAffiliationResponse respondToInvite(UUID affiliationId, UUID doctorId, boolean accept) {
        DoctorClinicAffiliation affiliation = affiliationRepository.findById(affiliationId)
                .orElseThrow(EntityNotFoundException::new);

        if (!affiliation.getDoctorId().equals(doctorId)) {
            throw new AccessDeniedException("Not authorized to respond to this affiliation invitation");
        }

        if (affiliation.getStatus() != AffiliationStatus.INVITED) {
            throw new IllegalStateException("Affiliation invitation is not in INVITED status");
        }

        affiliation.setStatus(accept ? AffiliationStatus.ACTIVE : AffiliationStatus.REMOVED);
        affiliation.setRespondedAt(Instant.now());
        DoctorClinicAffiliation saved = affiliationRepository.save(affiliation);

        AppUser doctor = userDirectoryService.findUserById(doctorId).orElse(null);
        Clinic clinic = clinicRepository.findById(affiliation.getClinicId()).orElse(null);

        return mapAffiliationResponse(saved, doctor, clinic);
    }

    @Override
    @Transactional
    public void removeDoctorFromRoster(UUID clinicId, UUID doctorId) {
        DoctorClinicAffiliation affiliation = affiliationRepository
                .findByDoctorIdAndClinicId(doctorId, clinicId)
                .orElseThrow(EntityNotFoundException::new);

        affiliation.setStatus(AffiliationStatus.REMOVED);
        affiliationRepository.save(affiliation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorAffiliationResponse> listAffiliatedDoctors(UUID clinicId) {
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(EntityNotFoundException::new);

        List<DoctorClinicAffiliation> affiliations = affiliationRepository
                .findByClinicIdAndStatus(clinicId, AffiliationStatus.ACTIVE);

        return affiliations.stream()
                .map(aff -> {
                    AppUser doctor = userDirectoryService.findUserById(aff.getDoctorId()).orElse(null);
                    return mapAffiliationResponse(aff, doctor, clinic);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DoctorAffiliationResponse> listDoctorAffiliations(UUID doctorId) {
        AppUser doctor = userDirectoryService.findUserById(doctorId)
                .orElseThrow(EntityNotFoundException::new);

        List<DoctorClinicAffiliation> affiliations = affiliationRepository.findByDoctorId(doctorId);

        return affiliations.stream()
                .map(aff -> {
                    Clinic clinic = clinicRepository.findById(aff.getClinicId()).orElse(null);
                    return mapAffiliationResponse(aff, doctor, clinic);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ClinicResponse> getClinicsByIds(Collection<UUID> clinicIds) {
        if (clinicIds == null || clinicIds.isEmpty()) {
            return Map.of();
        }
        return clinicRepository.findAllById(clinicIds).stream()
                .map(clinicMapper::toResponse)
                .collect(Collectors.toMap(ClinicResponse::id, c -> c));
    }

    @Override
    @Transactional(readOnly = true)
    public long countClinics() {
        return clinicRepository.count();
    }

    @Override
    @Transactional(readOnly = true)
    public long countPendingClinics() {
        return clinicRepository.countByApprovalStatus(ApprovalStatus.PENDING);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClinicResponse> listClinics(ApprovalStatus status, Pageable pageable) {
        if (status != null) {
            return clinicRepository.findByApprovalStatus(status, pageable).map(clinicMapper::toResponse);
        }
        return clinicRepository.findAll(pageable).map(clinicMapper::toResponse);
    }

    @Override
    @Transactional
    @org.springframework.cache.annotation.CacheEvict(cacheNames = com.elevate.health_care.common.config.CacheConfig.CACHE_CLINIC_PROFILE, key = "#clinicId")
    public ClinicResponse approveClinic(UUID clinicId) {
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(EntityNotFoundException::new);
        clinic.setApprovalStatus(ApprovalStatus.APPROVED);
        return clinicMapper.toResponse(clinicRepository.save(clinic));
    }

    @Override
    @Transactional
    @org.springframework.cache.annotation.CacheEvict(cacheNames = com.elevate.health_care.common.config.CacheConfig.CACHE_CLINIC_PROFILE, key = "#clinicId")
    public ClinicResponse rejectClinic(UUID clinicId, String reason) {
        Clinic clinic = clinicRepository.findById(clinicId)
                .orElseThrow(EntityNotFoundException::new);
        clinic.setApprovalStatus(ApprovalStatus.REJECTED);
        return clinicMapper.toResponse(clinicRepository.save(clinic));
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<com.elevate.health_care.features.availability.dto.ClinicSearchResult> searchClinics(
            com.elevate.health_care.features.availability.dto.ClinicSearchCriteria criteria,
            org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.jpa.domain.Specification<Clinic> spec =
                com.elevate.health_care.features.availability.specification.ClinicSearchSpecification.withCriteria(criteria);

        org.springframework.data.domain.Page<Clinic> clinicsPage = clinicRepository.findAll(spec, pageable);

        return clinicsPage.map(clinic -> new com.elevate.health_care.features.availability.dto.ClinicSearchResult(
                clinic.getId(),
                clinic.getName(),
                clinicMapper.toDto(clinic.getAddress()),
                clinic.getPhone(),
                clinic.getSpecialties() != null ? clinic.getSpecialties() : List.of(),
                clinic.getFacilities() != null ? clinic.getFacilities() : List.of(),
                clinic.getRatingAvg()
        ));
    }

    private DoctorAffiliationResponse mapAffiliationResponse(
            DoctorClinicAffiliation affiliation, AppUser doctor, Clinic clinic) {
        return new DoctorAffiliationResponse(
                affiliation.getId(),
                affiliation.getDoctorId(),
                doctor != null ? doctor.getName() : null,
                doctor != null ? doctor.getEmail() : null,
                affiliation.getClinicId(),
                clinic != null ? clinic.getName() : null,
                affiliation.getStatus(),
                affiliation.getInvitedAt(),
                affiliation.getRespondedAt());
    }
}
