package com.elevate.health_care.doctor.service;

import com.elevate.health_care.auth.entity.AppUser;
import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.doctor.dto.request.AvailabilitySlotRequest;
import com.elevate.health_care.doctor.dto.request.DoctorSearchCriteria;
import com.elevate.health_care.doctor.dto.request.UpdateDoctorRequest;
import com.elevate.health_care.doctor.dto.response.AvailabilitySlotResponse;
import com.elevate.health_care.doctor.dto.response.DoctorResponse;
import com.elevate.health_care.doctor.dto.response.DoctorSummaryResponse;
import com.elevate.health_care.doctor.entity.Doctor;
import com.elevate.health_care.doctor.entity.DoctorAvailability;
import com.elevate.health_care.specialty.entity.Specialty;
import com.elevate.health_care.doctor.mapper.DoctorMapper;
import com.elevate.health_care.doctor.repository.DoctorRepository;
import com.elevate.health_care.doctor.repository.DoctorSpecifications;
import com.elevate.health_care.specialty.repository.SpecialtyRepository;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;
    private final SpecialtyRepository specialtyRepository;
    private final DoctorMapper doctorMapper;

    @Override
    @Transactional(readOnly = true)
    public DoctorResponse getMyProfile() {
        return doctorMapper.toResponse(currentDoctorProfile());
    }

    @Override
    @Transactional
    public DoctorResponse updateMyProfile(UpdateDoctorRequest request) {
        AppUser user = currentUser();
        Doctor doctor = doctorRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    Doctor created = new Doctor();
                    created.setUser(user);
                    return created;
                });
        doctorMapper.applyUpdate(doctor, request);
        doctor.setSpecialties(resolveSpecialties(request.specialtyIds()));
        Doctor saved = doctorRepository.save(doctor);
        log.info("Doctor profile {} upserted for user {}", saved.getId(), user.getId());
        return doctorMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AvailabilitySlotResponse> getMyAvailability() {
        Doctor doctor = currentDoctorProfile();
        return doctor.getAvailability().stream()
                .map(doctorMapper::toAvailabilityResponse)
                .toList();
    }

    @Override
    @Transactional
    public List<AvailabilitySlotResponse> replaceMyAvailability(List<AvailabilitySlotRequest> slots) {
        Doctor doctor = currentDoctorProfile();
        List<DoctorAvailability> newSlots = slots.stream()
                .map(doctorMapper::toAvailabilityEntity)
                .toList();
        // Full-replace of the same collection instance (never reassign a
        // cascade=all-delete-orphan collection): clear() deletes the old rows on
        // flush, addAll() inserts the new ones — one idempotent transaction.
        doctor.getAvailability().clear();
        for (DoctorAvailability slot : newSlots) {
            slot.setDoctor(doctor);
            doctor.getAvailability().add(slot);
        }
        Doctor saved = doctorRepository.save(doctor);
        log.info("Doctor {} availability replaced with {} slots", saved.getId(), saved.getAvailability().size());
        return saved.getAvailability().stream()
                .map(doctorMapper::toAvailabilityResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DoctorSummaryResponse> search(DoctorSearchCriteria criteria, Pageable pageable) {
        return doctorRepository
                .findAll(DoctorSpecifications.from(criteria), pageable)
                .map(doctorMapper::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public DoctorResponse getDoctorById(UUID id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        MessageKeys.ERROR_DOCTOR_NOT_FOUND, "Doctor not found."));
        return doctorMapper.toResponse(doctor);
    }

    /**
     * The caller's own doctor profile (self-only). Requires the {@code DOCTOR}
     * role (enforced by {@code @PreAuthorize} on the controller — role gating
     * lives at the controller layer, never in the service). The profile may
     * legitimately not exist yet (it is created by the first
     * {@code PUT /v1/doctors/me}), hence {@link EntityNotFoundException}.
     */
    private Doctor currentDoctorProfile() {
        AppUser user = currentUser();
        return doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        MessageKeys.ERROR_DOCTOR_NOT_FOUND, "Doctor profile not found."));
    }

    private Set<Specialty> resolveSpecialties(List<UUID> specialtyIds) {
        if (specialtyIds == null || specialtyIds.isEmpty()) {
            return new LinkedHashSet<>();
        }
        Set<UUID> uniqueIds = new LinkedHashSet<>(specialtyIds);
        return uniqueIds.stream()
                .map(id -> specialtyRepository.findById(id)
                        .orElseThrow(() -> new EntityNotFoundException(
                                MessageKeys.ERROR_SPECIALTY_NOT_FOUND, "Specialty not found.")))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private AppUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUser user)) {
            throw new BadCredentialsException("Authenticated user required");
        }
        return user;
    }
}
