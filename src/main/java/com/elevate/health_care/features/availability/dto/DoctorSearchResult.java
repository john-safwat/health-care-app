package com.elevate.health_care.features.availability.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record DoctorSearchResult(
        UUID doctorId,
        String name,
        String email,
        String phone,
        String bio,
        List<String> specialties,
        BigDecimal pricePerVisit,
        List<UUID> affiliatedClinicIds
) {}
