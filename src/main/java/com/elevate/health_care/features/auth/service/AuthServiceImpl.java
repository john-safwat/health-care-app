package com.elevate.health_care.features.auth.service;

import com.elevate.health_care.common.exception.EmailAlreadyRegisteredException;
import com.elevate.health_care.common.exception.InvalidCredentialsException;
import com.elevate.health_care.common.exception.PhoneAlreadyRegisteredException;
import com.elevate.health_care.common.security.JWTService;
import com.elevate.health_care.features.admin.entity.AdminProfile;
import com.elevate.health_care.features.admin.entity.ClinicAdminProfile;
import com.elevate.health_care.features.admin.repository.AdminProfileRepository;
import com.elevate.health_care.features.admin.repository.ClinicAdminProfileRepository;
import com.elevate.health_care.features.auth.dto.AuthResponse;
import com.elevate.health_care.features.auth.dto.LoginRequest;
import com.elevate.health_care.features.auth.dto.RefreshTokenRequest;
import com.elevate.health_care.features.auth.dto.RegisterAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterClinicAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterDoctorRequest;
import com.elevate.health_care.features.auth.dto.RegisterDoctorRequest.CredentialInput;
import com.elevate.health_care.features.auth.dto.RegisterPatientRequest;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.RefreshToken;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.auth.repository.RefreshTokenRepository;
import com.elevate.health_care.features.doctor.entity.Credential;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import com.elevate.health_care.features.doctor.repository.DoctorProfileRepository;
import com.elevate.health_care.features.patient.entity.PatientProfile;
import com.elevate.health_care.features.patient.repository.PatientProfileRepository;
import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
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
 * {@link UserRoles} role, persists it, then persists the linked {@code *Profile} (whose
 * {@code @MapsId} copies the {@code AppUser.id}). Email/phone uniqueness is enforced by the
 * database ({@code users.email} / {@code users.phone} unique constraints); a
 * {@link DataIntegrityViolationException} from the save is rethrown as a domain exception — no
 * pre-save SELECT (CLAUDE.md §10). The email-vs-phone disambiguation inspects the constraint
 * name from the root cause; this is Postgres-specific (see {@link #duplicateException}).
 *
 * <p>{@link #login} and every {@code register*} method mint a fresh access token
 * ({@link JWTService#generateToken}) and refresh token ({@link JWTService#generateRefreshToken})
 * via {@link #toAuthResponse}, persisting the refresh token's SHA-256 hash as a
 * {@link RefreshToken} row so it can be revoked before its natural expiry.
 * {@link #refreshToken} rotates a presented refresh token — validates it, revokes it, and mints a
 * new access + refresh token pair — so presenting the same (now-revoked) token a second time is
 * rejected as reuse. {@link #logout} revokes a refresh token outright. Both translate a
 * malformed/expired/tampered token ({@link JwtException}) into the same
 * {@link InvalidCredentialsException} used by {@link #login}'s failure path, rather than letting
 * the raw JWT exception escape as an unhandled 500 (CLAUDE.md §10).
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthRepository appUserRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final ClinicAdminProfileRepository clinicAdminProfileRepository;
    private final AdminProfileRepository adminProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JWTService jwtService;

    @Override
    public AuthResponse login(LoginRequest request) {
        try {
            var authToken = new UsernamePasswordAuthenticationToken(request.email(), request.password());
            Authentication authentication = authenticationManager.authenticate(authToken);
            AppUser user = (AppUser) authentication.getPrincipal();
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

        PatientProfile profile = new PatientProfile();
        profile.setUser(user);
        profile.setDob(request.dob());
        profile.setAllergies(request.allergies());
        patientProfileRepository.save(profile);
        return toAuthResponse(user);
    }

    @Override
    @Transactional
    public AuthResponse registerDoctor(RegisterDoctorRequest request) {
        AppUser user = persistUser(request.name(), request.email(), request.phone(),
                request.password(), UserRoles.DOCTOR);

        DoctorProfile profile = new DoctorProfile();
        profile.setUser(user);
        profile.setBio(request.bio());
        profile.setSpecialties(request.specialties());
        profile.setPricePerVisit(request.pricePerVisit());
        List<Credential> credentials = request.credentials().stream()
                .map(input -> {
                    Credential credential = new Credential();
                    credential.setTitle(input.title());
                    credential.setIssuer(input.issuer());
                    credential.setYear(input.year());
                    credential.setDoctor(profile); // keep both sides of the bidirectional link in sync
                    return credential;
                })
                .toList();
        profile.setCredentials(credentials);
        doctorProfileRepository.save(profile);
        return toAuthResponse(user);
    }

    // Not self-service: gated behind @PreAuthorize("hasRole('ADMIN')") in AuthController.
    @Override
    @Transactional
    public AuthResponse registerClinicAdmin(RegisterClinicAdminRequest request) {
        AppUser user = persistUser(request.name(), request.email(), request.phone(),
                request.password(), UserRoles.CLINIC_ADMIN);

        ClinicAdminProfile profile = new ClinicAdminProfile();
        profile.setUser(user);
        profile.setPermissionsLevel(request.permissionsLevel());
        // clinicId is intentionally left null — assigned during provisioning by an Admin.
        clinicAdminProfileRepository.save(profile);
        return toAuthResponse(user);
    }

    // Not self-service: gated behind @PreAuthorize("hasRole('ADMIN')") in AuthController.
    @Override
    @Transactional
    public AuthResponse registerAdmin(RegisterAdminRequest request) {
        AppUser user = persistUser(request.name(), request.email(), request.phone(),
                request.password(), UserRoles.ADMIN);

        AdminProfile profile = new AdminProfile();
        profile.setUser(user);
        profile.setDepartment(request.department());
        profile.setPermissionsLevel(request.permissionsLevel());
        adminProfileRepository.save(profile);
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
