package com.elevate.health_care.features.admin.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.dto.ClinicAdminProfileResponse;
import com.elevate.health_care.features.admin.dto.ClinicAdminProfileUpdateRequest;
import com.elevate.health_care.features.admin.entity.ClinicAdminProfile;
import com.elevate.health_care.features.admin.mapper.ClinicAdminProfileMapper;
import com.elevate.health_care.features.admin.repository.ClinicAdminProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ClinicAdminProfileServiceImpl implements ClinicAdminProfileService {

    private final ClinicAdminProfileRepository clinicAdminProfileRepository;
    private final ClinicAdminProfileMapper clinicAdminProfileMapper;

    @Override
    @Transactional(readOnly = true)
    public ClinicAdminProfileResponse getMyProfile(UUID adminId) {
        ClinicAdminProfile profile = clinicAdminProfileRepository.findById(adminId)
                .orElseThrow(EntityNotFoundException::new);
        return clinicAdminProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional
    public ClinicAdminProfileResponse updateMyProfile(UUID adminId, ClinicAdminProfileUpdateRequest request) {
        ClinicAdminProfile profile = clinicAdminProfileRepository.findById(adminId)
                .orElseThrow(EntityNotFoundException::new);
        clinicAdminProfileMapper.applyUpdate(profile, request);
        return clinicAdminProfileMapper.toResponse(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public UUID getClinicId(UUID adminId) {
        ClinicAdminProfile profile = clinicAdminProfileRepository.findById(adminId)
                .orElseThrow(EntityNotFoundException::new);
        return profile.getClinicId();
    }

    @Override
    @Transactional
    public void createProfile(com.elevate.health_care.features.auth.enitity.AppUser user, com.elevate.health_care.features.auth.dto.RegisterClinicAdminRequest request) {
        ClinicAdminProfile profile = new ClinicAdminProfile();
        profile.setUser(user);
        profile.setPermissionsLevel(request.permissionsLevel());
        clinicAdminProfileRepository.save(profile);
    }
}
