package com.elevate.health_care.patient.service;

import com.elevate.health_care.auth.entity.AppUser;
import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.patient.dto.request.UpdatePatientRequest;
import com.elevate.health_care.patient.dto.response.PatientResponse;
import com.elevate.health_care.patient.entity.Patient;
import com.elevate.health_care.patient.mapper.PatientMapper;
import com.elevate.health_care.patient.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PatientServiceImpl implements PatientService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;

    @Override
    @Transactional
    public void createEmptyProfile(AppUser user) {
        Patient patient = new Patient();
        patient.setUser(user);
        patientRepository.saveAndFlush(patient);
        log.info("Empty patient profile created for user {}", user.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public PatientResponse getMyProfile() {
        return patientMapper.toResponse(findMyProfile());
    }

    @Override
    @Transactional
    public PatientResponse updateMyProfile(UpdatePatientRequest request) {
        Patient patient = findMyProfile();
        patient.setDateOfBirth(request.dateOfBirth());
        patient.setGender(request.gender());
        patient.setAddress(request.address());
        patient.setInsuranceProvider(request.insuranceProvider());
        patient.setPolicyNumber(request.policyNumber());
        patient.setMedicalHistory(request.medicalHistory());
        Patient updated = patientRepository.save(patient);
        log.info("Patient profile {} updated", updated.getId());
        return patientMapper.toResponse(updated);
    }

    private Patient findMyProfile() {
        AppUser user = currentUser();
        return patientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        MessageKeys.ERROR_PATIENT_PROFILE_NOT_FOUND, "Patient profile not found."));
    }

    private AppUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AppUser user)) {
            throw new BadCredentialsException("Authenticated user required");
        }
        return user;
    }
}
