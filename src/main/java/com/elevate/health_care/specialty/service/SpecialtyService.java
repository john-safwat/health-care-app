package com.elevate.health_care.specialty.service;

import com.elevate.health_care.specialty.dto.request.SpecialtyRequest;
import com.elevate.health_care.specialty.dto.response.SpecialtyResponse;
import java.util.List;
import java.util.UUID;

/**
 * Admin-managed reference data for the doctor-search specialty filter. Reads are
 * public to any authenticated user; writes are ADMIN-only (role gating lives at
 * the controller layer via {@code @PreAuthorize}, never in this service).
 */
public interface SpecialtyService {

    List<SpecialtyResponse> list();

    /**
     * Creates a specialty. Throws {@code DuplicateResourceException} (409) when a
     * specialty with the same (trimmed, case-sensitive) name already exists.
     */
    SpecialtyResponse create(SpecialtyRequest request);

    /**
     * Renames a specialty. Throws {@code EntityNotFoundException} (404) for an
     * unknown id and {@code DuplicateResourceException} (409) when another
     * specialty already holds the new name.
     */
    SpecialtyResponse update(UUID id, SpecialtyRequest request);

    /**
     * Deletes a specialty. Throws {@code EntityNotFoundException} (404) for an
     * unknown id and {@code DuplicateResourceException} (409) when the specialty
     * is still referenced by a doctor (FK from {@code doctor_specialty}).
     */
    void delete(UUID id);
}
