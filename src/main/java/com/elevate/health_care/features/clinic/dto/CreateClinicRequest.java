package com.elevate.health_care.features.clinic.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateClinicRequest(
        @NotBlank @Size(max = 255) String name,
        @Valid AddressDto address,
        @Size(max = 50) String phone,
        List<String> facilities,
        List<String> photos,
        List<String> specialties,
        List<@Valid WorkingHoursDto> workingHours,
        @Size(max = 100) String timezone
) {}
