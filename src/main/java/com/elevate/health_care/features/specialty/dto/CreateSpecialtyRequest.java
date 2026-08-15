package com.elevate.health_care.features.specialty.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateSpecialtyRequest(
        @NotBlank @Pattern(regexp = "^[A-Z0-9_]+$", message = "{validation.specialty.codeFormat}") @Size(max = 50) String code,
        @NotBlank @Size(max = 100) String nameEn,
        @NotBlank @Size(max = 100) String nameAr,
        @Size(max = 2000) String descriptionEn,
        @Size(max = 2000) String descriptionAr,
        @Size(max = 500) String iconUrl,
        Boolean isActive
) {}
