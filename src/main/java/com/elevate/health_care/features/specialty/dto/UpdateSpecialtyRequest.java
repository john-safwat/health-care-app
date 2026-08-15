package com.elevate.health_care.features.specialty.dto;

import jakarta.validation.constraints.Size;

public record UpdateSpecialtyRequest(
        @Size(max = 100) String nameEn,
        @Size(max = 100) String nameAr,
        @Size(max = 2000) String descriptionEn,
        @Size(max = 2000) String descriptionAr,
        @Size(max = 500) String iconUrl,
        Boolean isActive
) {}
