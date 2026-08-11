package com.elevate.health_care.common.enums;

/**
 * Gender options shared by the {@code patient} and {@code doctor} features
 * (PRD). Kept deliberately small and non-clinical; extend via the enum if the
 * product adds values.
 */
public enum Gender {
    MALE,
    FEMALE,
    OTHER,
    PREFER_NOT_TO_SAY
}
