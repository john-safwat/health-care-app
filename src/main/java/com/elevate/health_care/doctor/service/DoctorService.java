package com.elevate.health_care.doctor.service;

import com.elevate.health_care.doctor.dto.request.AvailabilitySlotRequest;
import com.elevate.health_care.doctor.dto.request.DoctorSearchCriteria;
import com.elevate.health_care.doctor.dto.request.UpdateDoctorRequest;
import com.elevate.health_care.doctor.dto.response.AvailabilitySlotResponse;
import com.elevate.health_care.doctor.dto.response.DoctorResponse;
import com.elevate.health_care.doctor.dto.response.DoctorSummaryResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Doctor-profile operations. The {@code /me} family is self-only — the caller
 * is taken from the {@code SecurityContext}, never from the request
 * (same rule as the patient feature), and additionally requires the
 * {@code DOCTOR} role (a {@code PATIENT} must never self-create a doctor
 * profile). The search/browse surface is intentionally public-read to any
 * authenticated user.
 */
public interface DoctorService {

    DoctorResponse getMyProfile();

    /**
     * Upserts the caller's profile: creates the {@code Doctor} row on first
     * call (there is no auto-create at signup and no admin flow yet), otherwise
     * full-replaces it.
     */
    DoctorResponse updateMyProfile(UpdateDoctorRequest request);

    List<AvailabilitySlotResponse> getMyAvailability();

    /**
     * Replaces the caller's whole weekly schedule (idempotent full-replace of
     * the slot list).
     */
    List<AvailabilitySlotResponse> replaceMyAvailability(List<AvailabilitySlotRequest> slots);

    Page<DoctorSummaryResponse> search(DoctorSearchCriteria criteria, Pageable pageable);

    DoctorResponse getDoctorById(UUID id);
}
