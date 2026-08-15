package com.elevate.health_care.features.auth.controller;

import com.elevate.health_care.common.respose.BaseResponseBody;
import com.elevate.health_care.features.auth.dto.AuthResponse;
import com.elevate.health_care.features.auth.dto.ForgotPasswordRequest;
import com.elevate.health_care.features.auth.dto.LoginRequest;
import com.elevate.health_care.features.auth.dto.RefreshTokenRequest;
import com.elevate.health_care.features.auth.dto.RegisterAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterClinicAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterDoctorRequest;
import com.elevate.health_care.features.auth.dto.RegisterPatientRequest;
import com.elevate.health_care.features.auth.dto.ResetPasswordRequest;
import com.elevate.health_care.features.auth.dto.VerifyOtpRequest;
import com.elevate.health_care.features.auth.dto.VerifyOtpResponse;
import com.elevate.health_care.features.auth.service.AuthService;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentication + registration endpoints for all four roles. Mapped at {@code /v1/auth}, not
 * {@code /api/v1/auth} — {@code server.servlet.context-path=/api} already prefixes every mapping
 * (see {@code PatientProfileController}'s javadoc), so the effective client-facing path is
 * {@code /api/v1/auth/...}.
 *
 * <p>{@link #login}, {@link #refresh}, {@link #logout}, {@link #registerPatient},
 * {@link #registerDoctor}, {@link #forgotPassword}, {@link #verifyOtp}, and {@link #resetPassword}
 * are public ({@code SecurityConstants.publicApis()}).
 * {@link #registerClinicAdmin} and {@link #registerAdmin} are not self-service — they require an
 * authenticated {@code ADMIN}, enforced per-method since this controller (unlike the
 * role-profile controllers) mixes public and authenticated endpoints.
 */
@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<BaseResponseBody<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(response, "Login successful", HttpStatus.OK));
    }

    @PostMapping("/refresh")
    public ResponseEntity<BaseResponseBody<AuthResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(response, "Token refreshed", HttpStatus.OK));
    }

    @PostMapping("/logout")
    public ResponseEntity<BaseResponseBody<Void>> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(null, "Logged out successfully", HttpStatus.OK));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<BaseResponseBody<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(null, "If the email is registered, a password reset code has been sent", HttpStatus.OK));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<BaseResponseBody<VerifyOtpResponse>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        VerifyOtpResponse response = authService.verifyOtp(request);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(response, "OTP verified successfully", HttpStatus.OK));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<BaseResponseBody<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return BaseResponseBody.toResponseEntity(
                BaseResponseBody.success(null, "Password reset successfully", HttpStatus.OK));
    }

    @PostMapping("/register/patient")
    public ResponseEntity<BaseResponseBody<AuthResponse>> registerPatient(
            @Valid @RequestBody RegisterPatientRequest request) {
        AuthResponse response = authService.registerPatient(request);
        return ResponseEntity.created(URI.create("/api/v1/patients/me"))
                .body(BaseResponseBody.success(response, "Patient registered", HttpStatus.CREATED));
    }

    @PostMapping("/register/doctor")
    public ResponseEntity<BaseResponseBody<AuthResponse>> registerDoctor(
            @Valid @RequestBody RegisterDoctorRequest request) {
        AuthResponse response = authService.registerDoctor(request);
        return ResponseEntity.created(URI.create("/api/v1/doctors/me"))
                .body(BaseResponseBody.success(response, "Doctor registered", HttpStatus.CREATED));
    }

    /** Not self-service: only an existing platform Admin can provision a ClinicAdmin. */
    @PostMapping("/register/clinic-admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BaseResponseBody<AuthResponse>> registerClinicAdmin(
            @Valid @RequestBody RegisterClinicAdminRequest request) {
        AuthResponse response = authService.registerClinicAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(BaseResponseBody.success(response, "Clinic admin registered", HttpStatus.CREATED));
    }

    /** Not self-service: only an existing platform Admin can provision another Admin. */
    @PostMapping("/register/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<BaseResponseBody<AuthResponse>> registerAdmin(
            @Valid @RequestBody RegisterAdminRequest request) {
        AuthResponse response = authService.registerAdmin(request);
        return ResponseEntity.created(URI.create("/api/v1/admins/me"))
                .body(BaseResponseBody.success(response, "Admin registered", HttpStatus.CREATED));
    }
}
