package com.elevate.health_care.features.admin.dto;

import jakarta.validation.constraints.Size;

public record ClinicApprovalRequest(
        @Size(max = 500) String reason
) {}
