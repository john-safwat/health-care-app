package com.elevate.health_care.features.admin.dto;

import jakarta.validation.constraints.Size;

public record ClinicAdminProfileUpdateRequest(
        @Size(max = 255) String permissionsLevel
) {}
