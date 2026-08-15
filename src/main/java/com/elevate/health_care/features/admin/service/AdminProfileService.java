package com.elevate.health_care.features.admin.service;

import com.elevate.health_care.features.admin.controller.AdminProfileController;
import com.elevate.health_care.features.admin.dto.AdminProfileResponse;
import com.elevate.health_care.features.admin.dto.AdminProfileUpdateRequest;
import java.util.UUID;

/**
 * Self-service admin-profile business logic. An interface (CLAUDE.md §6, Dependency Inversion)
 * so {@link AdminProfileController} depends on this abstraction rather than
 * {@link AdminProfileServiceImpl} directly.
 */
public interface AdminProfileService {

    AdminProfileResponse getMyProfile(UUID adminId);

    AdminProfileResponse updateMyProfile(UUID adminId, AdminProfileUpdateRequest request);

    void createProfile(com.elevate.health_care.features.auth.enitity.AppUser user, com.elevate.health_care.features.auth.dto.RegisterAdminRequest request);
}
