package com.elevate.health_care.features.availability.dto;

import com.elevate.health_care.features.clinic.dto.AddressDto;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ClinicSearchResult(
        UUID clinicId,
        String name,
        AddressDto address,
        String phone,
        List<String> specialties,
        List<String> facilities,
        BigDecimal ratingAvg
) {}
