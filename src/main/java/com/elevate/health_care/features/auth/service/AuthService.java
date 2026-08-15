package com.elevate.health_care.features.auth.service;

import com.elevate.health_care.features.auth.dto.AuthResponse;
import com.elevate.health_care.features.auth.dto.ForgotPasswordRequest;
import com.elevate.health_care.features.auth.dto.LoginRequest;
import com.elevate.health_care.features.auth.dto.RefreshTokenRequest;
import com.elevate.health_care.features.auth.dto.RegisterAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterClinicAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterDoctorRequest;
import com.elevate.health_care.features.auth.dto.RegisterPatientRequest;
import com.elevate.health_care.features.auth.dto.ResetPasswordRequest;

/**
 * Authentication + registration for all four roles. {@link AuthServiceImpl} is the sole
 * implementation today; the interface exists so callers (controllers, tests) depend on this
 * abstraction rather than the concrete class (CLAUDE.md §6 — Dependency Inversion).
 *
 * <p>{@link #registerClinicAdmin} and {@link #registerAdmin} are gated behind
 * {@code @PreAuthorize("hasRole('ADMIN')")} in {@code AuthController} — only an existing platform
 * Admin can provision ClinicAdmins/Admins; they are never self-service.
 */
public interface AuthService {

    AuthResponse login(LoginRequest request);

    AuthResponse registerPatient(RegisterPatientRequest request);

    AuthResponse registerDoctor(RegisterDoctorRequest request);

    AuthResponse registerClinicAdmin(RegisterClinicAdminRequest request);

    AuthResponse registerAdmin(RegisterAdminRequest request);

    /**
     * Rotates a refresh token: validates it (signature, expiry, not-already-revoked), mints a
     * fresh access token, retires the presented refresh token, and mints+returns a new one.
     */
    AuthResponse refreshToken(RefreshTokenRequest request);

    /** Revokes a refresh token. Idempotent — an unknown or already-revoked token is not an error. */
    void logout(RefreshTokenRequest request);

    /**
     * Initiates a password reset by generating a secure, rate-limited OTP and emailing it to the user.
     * Always behaves idempotently without leaking whether the email exists (anti-enumeration).
     */
    void forgotPassword(ForgotPasswordRequest request);

    /**
     * Resets the user's password using a valid, unexpired OTP and revokes all existing sessions.
     */
    void resetPassword(ResetPasswordRequest request);
}
