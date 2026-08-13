package com.elevate.health_care.features.patient.entity;

/**
 * Relationship of a {@link Dependent} to the owning patient. Persisted as a string via
 * {@code @Enumerated(EnumType.STRING)} on the {@link Dependent#relationship} field so the
 * enum order can change without corrupting stored rows.
 */
public enum DependentRelationship {
    SPOUSE,
    CHILD,
    PARENT,
    SIBLING,
    OTHER
}