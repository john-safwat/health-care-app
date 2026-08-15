package com.elevate.health_care.features.admin.dto;

import java.util.UUID;

public record ClinicAdminProfileResponse(
        UUID id,
        String name,
        String email,
        String phone,
        String permissionsLevel,
        UUID clinicId
) {}
