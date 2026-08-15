package com.elevate.health_care.features.availability.dto;

public record ClinicSearchCriteria(
        String query,
        String specialty,
        String city
) {}
