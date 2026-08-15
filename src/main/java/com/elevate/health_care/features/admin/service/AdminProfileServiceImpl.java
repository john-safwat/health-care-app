package com.elevate.health_care.features.admin.service;

import com.elevate.health_care.common.exception.EntityNotFoundException;
import com.elevate.health_care.features.admin.dto.AdminProfileResponse;
import com.elevate.health_care.features.admin.dto.AdminProfileUpdateRequest;
import com.elevate.health_care.features.admin.entity.AdminProfile;
import com.elevate.health_care.features.admin.mapper.AdminProfileMapper;
import com.elevate.health_care.features.admin.repository.AdminProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** {@link AdminProfileService} implementation. */
@Service
@RequiredArgsConstructor
public class AdminProfileServiceImpl implements AdminProfileService {

    private final AdminProfileRepository adminProfileRepository;
    private final AdminProfileMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public AdminProfileResponse getMyProfile(UUID adminId) {
        return mapper.toResponse(findProfile(adminId));
    }

    @Override
    @Transactional
    public AdminProfileResponse updateMyProfile(UUID adminId, AdminProfileUpdateRequest request) {
        AdminProfile profile = findProfile(adminId);
        mapper.applyUpdate(profile, request);
        return mapper.toResponse(profile);
    }

    private AdminProfile findProfile(UUID adminId) {
        return adminProfileRepository.findById(adminId).orElseThrow(EntityNotFoundException::new);
    }

    @Override
    @Transactional
    public void createProfile(com.elevate.health_care.features.auth.enitity.AppUser user, com.elevate.health_care.features.auth.dto.RegisterAdminRequest request) {
        AdminProfile profile = new AdminProfile();
        profile.setUser(user);
        profile.setDepartment(request.department());
        profile.setPermissionsLevel(request.permissionsLevel());
        adminProfileRepository.save(profile);
    }
}
