package com.elevate.health_care.features.auth.service;

import com.elevate.health_care.common.exception.EmailAlreadyRegisteredException;
import com.elevate.health_care.common.exception.InvalidCredentialsException;
import com.elevate.health_care.common.exception.PhoneAlreadyRegisteredException;
import com.elevate.health_care.common.security.JWTService;
import com.elevate.health_care.features.admin.service.AdminProfileService;
import com.elevate.health_care.features.admin.service.ClinicAdminProfileService;
import com.elevate.health_care.features.auth.dto.AuthResponse;
import com.elevate.health_care.features.auth.dto.LoginRequest;
import com.elevate.health_care.features.auth.dto.RefreshTokenRequest;
import com.elevate.health_care.features.auth.dto.RegisterAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterClinicAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterDoctorRequest;
import com.elevate.health_care.features.auth.dto.RegisterPatientRequest;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.RefreshToken;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.auth.repository.RefreshTokenRepository;
import com.elevate.health_care.features.doctor.service.DoctorProfileService;
import com.elevate.health_care.features.patient.service.PatientProfileService;
import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.EnumSet;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * {@link AuthService} implementation.
 *
 * <p>{@link #login} delegates the credential check to the existing {@link AuthenticationManager}
 * (backed by {@code AppAuthenticationProvider}, which loads the user via {@link AuthRepository}
 * and matches the password with the {@link PasswordEncoder}). Both failure modes — no such
 * email and a wrong password — surface from the provider as the same
 * {@link AuthenticationException}; {@link #login} collapses them into a single
 * {@link InvalidCredentialsException} so a failed login never reveals which side failed.
 *
 * <p>Each {@code register*} method builds an {@link AppUser} carrying a single-element
 * {@link UserRoles} role, persists it, then delegates to the respective profile service.
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthRepository appUserRepository;
    private final PatientProfileService patientProfileService;
    private final DoctorProfileService doctorProfileService;
    private final ClinicAdminProfileService clinicAdminProfileService;
    private final AdminProfileService adminProfileService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final com.elevate.health_care.features.auth.repository.PasswordResetOtpRepository passwordResetOtpRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JWTService jwtService;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;
    private final java.security.SecureRandom secureRandom = new java.security.SecureRandom();

    @Override
    public AuthResponse login(LoginRequest request) {
        try {
            var authToken = new UsernamePasswordAuthenticationToken(request.email(), request.password());
            Authentication authentication = authenticationManager.authenticate(authToken);
            AppUser user = (AppUser) authentication.getPrincipal();

            eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AuthDomainEvent(
                    user.getId(),
                    user.getEmail(),
                    user.getName(),
                    com.elevate.health_care.features.notification.entity.NotificationType.AUTH_LOGIN,
                    "Security Alert: New Login to Your Account",
                    "Hello " + user.getName() + ", you have successfully logged in to your Elevate Health Care account."
            ));

            return toAuthResponse(user);
        } catch (AuthenticationException ex) {
            // Same exception for "no such email" and "wrong password" — never reveal which.
            throw new InvalidCredentialsException();
        }
    }

    @Override
    @Transactional
    public AuthResponse registerPatient(RegisterPatientRequest request) {
        AppUser user = persistUser(request.name(), request.email(), request.phone(),
                request.password(), UserRoles.PATIENT);
        patientProfileService.createProfile(user, request);

        eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AuthDomainEvent(
                user.getId(),
                user.getEmail(),
                user.getName(),
                com.elevate.health_care.features.notification.entity.NotificationType.AUTH_REGISTER,
                "Welcome to Elevate Health Care",
                "Welcome to Elevate Health Care, " + user.getName() + "! Your account has been registered."
        ));

        return toAuthResponse(user);
    }

    @Override
    @Transactional
    public AuthResponse registerDoctor(RegisterDoctorRequest request) {
        AppUser user = persistUser(request.name(), request.email(), request.phone(),
                request.password(), UserRoles.DOCTOR);
        doctorProfileService.createProfile(user, request);

        eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AuthDomainEvent(
                user.getId(),
                user.getEmail(),
                user.getName(),
                com.elevate.health_care.features.notification.entity.NotificationType.AUTH_REGISTER,
                "Welcome to Elevate Health Care",
                "Welcome to Elevate Health Care, " + user.getName() + "! Your account has been registered."
        ));

        return toAuthResponse(user);
    }

    // Not self-service: gated behind @PreAuthorize("hasRole('ADMIN')") in AuthController.
    @Override
    @Transactional
    public AuthResponse registerClinicAdmin(RegisterClinicAdminRequest request) {
        AppUser user = persistUser(request.name(), request.email(), request.phone(),
                request.password(), UserRoles.CLINIC_ADMIN);
        clinicAdminProfileService.createProfile(user, request);

        eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AuthDomainEvent(
                user.getId(),
                user.getEmail(),
                user.getName(),
                com.elevate.health_care.features.notification.entity.NotificationType.AUTH_REGISTER,
                "Welcome to Elevate Health Care",
                "Welcome to Elevate Health Care, " + user.getName() + "! Your account has been registered."
        ));

        return toAuthResponse(user);
    }

    // Not self-service: gated behind @PreAuthorize("hasRole('ADMIN')") in AuthController.
    @Override
    @Transactional
    public AuthResponse registerAdmin(RegisterAdminRequest request) {
        AppUser user = persistUser(request.name(), request.email(), request.phone(),
                request.password(), UserRoles.ADMIN);
        adminProfileService.createProfile(user, request);

        eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AuthDomainEvent(
                user.getId(),
                user.getEmail(),
                user.getName(),
                com.elevate.health_care.features.notification.entity.NotificationType.AUTH_REGISTER,
                "Welcome to Elevate Health Care",
                "Welcome to Elevate Health Care, " + user.getName() + "! Your account has been registered."
        ));

        return toAuthResponse(user);
    }

    /**
     * Builds and persists an {@link AppUser} with the given single role. Maps a
     * {@link DataIntegrityViolationException} from the unique-constraint save to the matching
     * domain exception — there is no pre-save existence check, so the DB constraint is the sole
     * authority (CLAUDE.md §10).
     */
    private AppUser persistUser(String name, String email, String phone, String rawPassword, UserRoles role) {
        AppUser user = new AppUser();
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRoles(EnumSet.of(role));
        try {
            return appUserRepository.save(user);
        } catch (DataIntegrityViolationException ex) {
            throw duplicateException(ex);
        }
    }

    @Override
    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String presentedToken = request.refreshToken();
        try {
            AppUser user = appUserRepository.findById(UUID.fromString(jwtService.extractUserId(presentedToken)))
                    .orElseThrow(InvalidCredentialsException::new);
            if (!jwtService.isValid(presentedToken, user)) {
                throw new InvalidCredentialsException();
            }
            // Reuse detection: a presented token that isn't tracked, or is already revoked
            // (already rotated away by an earlier /refresh, or logged out), is rejected outright
            // rather than silently minting new tokens for it.
            RefreshToken stored = refreshTokenRepository.findByTokenHash(hashToken(presentedToken))
                    .filter(rt -> !rt.isRevoked())
                    .orElseThrow(InvalidCredentialsException::new);
            stored.setRevoked(true);

            String accessToken = jwtService.generateToken(user);
            String newRefreshToken = jwtService.generateRefreshToken(user.getId().toString());
            persistRefreshToken(user, newRefreshToken);
            return new AuthResponse(user.getId(), user.getEmail(), user.getName(), user.getRoles(),
                    accessToken, newRefreshToken);
        } catch (JwtException | IllegalArgumentException ex) {
            // Malformed/expired/tampered token, or an "id" claim that isn't a valid UUID.
            throw new InvalidCredentialsException();
        }
    }

    @Override
    @Transactional
    public void logout(RefreshTokenRequest request) {
        // No JWT parsing/validation needed here — hashing the presented string and looking it up
        // is enough; an unknown or already-revoked hash simply matches nothing (idempotent).
        refreshTokenRepository.findByTokenHash(hashToken(request.refreshToken()))
                .ifPresent(rt -> rt.setRevoked(true));
    }

    @Override
    @Transactional
    public void forgotPassword(com.elevate.health_care.features.auth.dto.ForgotPasswordRequest request) {
        java.util.Optional<AppUser> userOpt = appUserRepository.findByEmail(request.email().trim().toLowerCase());
        if (userOpt.isEmpty()) {
            // Anti-enumeration: Return silently so email existence is not leaked
            return;
        }

        AppUser user = userOpt.get();
        java.time.Instant oneHourAgo = java.time.Instant.now().minus(java.time.Duration.ofHours(1));
        long recentRequests = passwordResetOtpRepository.countByUserIdAndCreatedAtAfter(user.getId(), oneHourAgo);
        if (recentRequests >= 3) {
            // Rate limit: max 3 OTP requests per hour per account
            return;
        }

        // Invalidate prior unused OTPs for this user
        passwordResetOtpRepository.invalidateActiveOtpsForUser(user.getId());

        // Generate cryptographically secure 6-digit numeric OTP
        int codeInt = secureRandom.nextInt(1_000_000);
        String rawOtp = String.format("%06d", codeInt);

        com.elevate.health_care.features.auth.enitity.PasswordResetOtp otp =
                new com.elevate.health_care.features.auth.enitity.PasswordResetOtp();
        otp.setUser(user);
        otp.setOtpHash(hashToken(rawOtp));
        otp.setExpiresAt(java.time.Instant.now().plus(java.time.Duration.ofMinutes(10)));
        otp.setUsed(false);
        otp.setAttemptCount(0);
        passwordResetOtpRepository.save(otp);

        eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AuthDomainEvent(
                user.getId(),
                user.getEmail(),
                user.getName(),
                com.elevate.health_care.features.notification.entity.NotificationType.AUTH_PASSWORD_RESET_OTP,
                "Password Reset Code",
                "Your Elevate Health Care password reset code is: " + rawOtp + ". This code expires in 10 minutes. If you did not request this, please ignore this email."
        ));
    }

    @Override
    @Transactional
    public void resetPassword(com.elevate.health_care.features.auth.dto.ResetPasswordRequest request) {
        AppUser user = appUserRepository.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(com.elevate.health_care.common.exception.InvalidOtpException::new);

        com.elevate.health_care.features.auth.enitity.PasswordResetOtp otp = passwordResetOtpRepository
                .findFirstByUserIdAndUsedFalseOrderByCreatedAtDesc(user.getId())
                .orElseThrow(com.elevate.health_care.common.exception.InvalidOtpException::new);

        if (otp.getExpiresAt().isBefore(java.time.Instant.now())) {
            otp.setUsed(true);
            passwordResetOtpRepository.save(otp);
            throw new com.elevate.health_care.common.exception.InvalidOtpException();
        }

        if (otp.getAttemptCount() >= 5) {
            otp.setUsed(true);
            passwordResetOtpRepository.save(otp);
            throw new com.elevate.health_care.common.exception.OtpRateLimitExceededException();
        }

        String presentedHash = hashToken(request.otp().trim());
        if (!otp.getOtpHash().equals(presentedHash)) {
            int newAttempts = otp.getAttemptCount() + 1;
            otp.setAttemptCount(newAttempts);
            if (newAttempts >= 5) {
                otp.setUsed(true);
            }
            passwordResetOtpRepository.save(otp);
            throw new com.elevate.health_care.common.exception.InvalidOtpException();
        }

        // OTP is valid
        otp.setUsed(true);
        passwordResetOtpRepository.save(otp);

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        appUserRepository.save(user);

        // Revoke all existing sessions / refresh tokens
        refreshTokenRepository.revokeAllByUserId(user.getId());

        // Send confirmation email
        eventPublisher.publishEvent(new com.elevate.health_care.features.notification.event.AuthDomainEvent(
                user.getId(),
                user.getEmail(),
                user.getName(),
                com.elevate.health_care.features.notification.entity.NotificationType.AUTH_PASSWORD_RESET_SUCCESS,
                "Password Changed Successfully",
                "Hello " + user.getName() + ", your Elevate Health Care password has been successfully reset. If you did not make this change, please contact support immediately."
        ));
    }

    private AuthResponse toAuthResponse(AppUser user) {
        String accessToken = jwtService.generateToken(user);
        String refreshToken = jwtService.generateRefreshToken(user.getId().toString());
        persistRefreshToken(user, refreshToken);
        return new AuthResponse(user.getId(), user.getEmail(), user.getName(), user.getRoles(),
                accessToken, refreshToken);
    }

    private void persistRefreshToken(AppUser user, String refreshTokenValue) {
        RefreshToken record = new RefreshToken();
        record.setUser(user);
        record.setTokenHash(hashToken(refreshTokenValue));
        record.setExpiresAt(jwtService.extractExpiration(refreshTokenValue));
        refreshTokenRepository.save(record);
    }

    /**
     * SHA-256 (not {@link PasswordEncoder}/BCrypt) is deliberate: a refresh token is already a
     * long, high-entropy, cryptographically-random-ish string (not a low-entropy human password),
     * so a fast, deterministic hash is both sufficient and — unlike BCrypt's random per-call salt
     * — necessary for an exact-match lookup ({@link RefreshTokenRepository#findByTokenHash}).
     */
    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException ex) {
            // SHA-256 is a JDK-guaranteed algorithm (Java Cryptography Architecture Standard
            // Algorithm Names) - every compliant JVM supports it, so this is unreachable.
            throw new IllegalStateException("SHA-256 MessageDigest unavailable", ex);
        }
    }

    /**
     * Translates a unique-constraint violation into a domain exception. The constraint is
     * disambiguated by scanning the cause-chain messages for {@code phone} vs {@code email}
     * (Postgres reports {@code duplicate key value violates unique constraint "users_phone_key"}
     * / {@code "users_email_key"}). Default falls to email. The cause text is never logged — it
     * contains the offending value (PII). This heuristic is Postgres-specific (CLAUDE.md §5.4).
     */
    private RuntimeException duplicateException(DataIntegrityViolationException ex) {
        String text = causeChainText(ex);
        if (text.contains("phone")) {
            return new PhoneAlreadyRegisteredException();
        }
        return new EmailAlreadyRegisteredException();
    }

    private String causeChainText(Throwable throwable) {
        StringBuilder sb = new StringBuilder();
        Throwable current = throwable;
        while (current != null) {
            if (current.getMessage() != null) {
                sb.append(current.getMessage()).append(' ');
            }
            current = current.getCause();
        }
        return sb.toString().toLowerCase();
    }
}
