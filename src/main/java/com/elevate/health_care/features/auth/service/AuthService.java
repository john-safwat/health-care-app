package com.elevate.health_care.features.auth.service;

import com.elevate.health_care.features.auth.dto.AuthResponse;
import com.elevate.health_care.features.auth.dto.LoginRequest;
import com.elevate.health_care.features.auth.dto.RegisterAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterClinicAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterDoctorRequest;
import com.elevate.health_care.features.auth.dto.RegisterPatientRequest;

/**
 * Authentication + registration for all four roles. {@link AuthServiceImpl} is the sole
 * implementation today; the interface exists so callers (controllers, tests) depend on this
 * abstraction rather than the concrete class (CLAUDE.md §6 — Dependency Inversion).
 *
 * <p>{@link #registerClinicAdmin} and {@link #registerAdmin} are not self-service: once a
 * controller exposes them, gate behind {@code @PreAuthorize("hasRole('ADMIN')")} so only an
 * existing platform Admin can provision ClinicAdmins/Admins.
 */
public interface AuthService {

    AuthResponse login(LoginRequest request);

    AuthResponse registerPatient(RegisterPatientRequest request);

    AuthResponse registerDoctor(RegisterDoctorRequest request);

    AuthResponse registerClinicAdmin(RegisterClinicAdminRequest request);

    AuthResponse registerAdmin(RegisterAdminRequest request);
}
