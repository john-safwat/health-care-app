package com.elevate.health_care.features.clinic.dto;

import java.math.BigDecimal;

public record AddressDto(
        String street,
        String city,
        String state,
        String postalCode,
        String country,
        BigDecimal lat,
        BigDecimal lng
) {}
