package com.elevate.health_care.features.admin.service;

import com.elevate.health_care.features.admin.dto.ClinicAdminProfileResponse;
import com.elevate.health_care.features.admin.dto.ClinicAdminProfileUpdateRequest;
import java.util.UUID;

public interface ClinicAdminProfileService {

    ClinicAdminProfileResponse getMyProfile(UUID adminId);

    ClinicAdminProfileResponse updateMyProfile(UUID adminId, ClinicAdminProfileUpdateRequest request);

    UUID getClinicId(UUID adminId);
}
