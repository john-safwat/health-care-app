package com.elevate.health_care.features.auth.enitity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum UserRoles {
    PATIENT("PATIENT"), DOCTOR("DOCTOR"), CLINIC_ADMIN("CLINIC_ADMIN"), ADMIN("ADMIN");

    private final String value;

    public static UserRoles fromValue(String value) {
        return switch (value) {
            case "patient" -> PATIENT;
            case "doctor" -> DOCTOR;
            case "clinic_admin" -> CLINIC_ADMIN;
            case "admin" -> ADMIN;
            default -> throw new IllegalArgumentException("Invalid UserRole value: " + value);
        };
    }
}
