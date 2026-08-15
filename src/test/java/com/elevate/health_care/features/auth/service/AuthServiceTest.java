package com.elevate.health_care.features.auth.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.elevate.health_care.features.auth.dto.RegisterDoctorRequest.CredentialInput;
import com.elevate.health_care.features.auth.dto.RegisterPatientRequest;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.RefreshToken;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.auth.repository.RefreshTokenRepository;
import com.elevate.health_care.features.doctor.service.DoctorProfileService;
import com.elevate.health_care.features.patient.service.PatientProfileService;
import io.jsonwebtoken.MalformedJwtException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Pure-Mockito unit tests for {@link AuthServiceImpl} (exercised through the {@link AuthService}
 * abstraction it implements) — no Spring context, no database. The
 * {@link AuthenticationManager} / repositories are stubbed so login success/failure and all four
 * registration paths exercise only the service's own logic.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthRepository appUserRepository;
    @Mock
    private PatientProfileService patientProfileService;
    @Mock
    private DoctorProfileService doctorProfileService;
    @Mock
    private ClinicAdminProfileService clinicAdminProfileService;
    @Mock
    private AdminProfileService adminProfileService;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JWTService jwtService;

    @InjectMocks
    private AuthServiceImpl authService;

    private static final String STRONG_PASSWORD = "Str0ng!Passw0rd";

    /**
     * Every success path (login, all four register*, refreshToken) mints tokens via
     * {@code jwtService} and persists a {@link RefreshToken} row — {@code lenient()} because not
     * every test in this class reaches that point (e.g. the failure-path tests below).
     */
    @BeforeEach
    void stubTokenIssuance() {
        lenient().when(jwtService.generateToken(any())).thenReturn("access-token");
        lenient().when(jwtService.generateRefreshToken(anyString())).thenReturn("refresh-token");
        lenient().when(jwtService.extractExpiration(anyString())).thenReturn(Instant.now().plusSeconds(3600));
    }

    private AppUser appUser(UserRoles role) {
        AppUser user = new AppUser();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
        user.setName("User");
        user.setPhone("+201234567890");
        user.setRoles(Set.of(role));
        return user;
    }

    // ---- login ----

    @Test
    void login_success_returnsAuthResponse() {
        AppUser user = appUser(UserRoles.PATIENT);
        Authentication auth = new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(auth);

        AuthResponse response = authService.login(new LoginRequest("user@example.com", "any"));

        assertEquals(user.getId(), response.userId());
        assertEquals("user@example.com", response.email());
        assertTrue(response.roles().contains(UserRoles.PATIENT));
        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void login_noSuchEmail_throwsInvalidCredentials() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("no such user"));

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("nobody@example.com", "any")));
    }

    @Test
    void login_wrongPassword_throwsSameInvalidCredentials() {
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("bad password"));

        assertThrows(InvalidCredentialsException.class,
                () -> authService.login(new LoginRequest("user@example.com", "wrong")));
    }

    // ---- registration ----

    @Test
    void registerPatient_success_assignsPatientRoleAndSavesProfile() {
        when(passwordEncoder.encode(STRONG_PASSWORD)).thenReturn("hashed");
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        AuthResponse response = authService.registerPatient(new RegisterPatientRequest(
                "Jane", "jane@example.com", "+201234567890", STRONG_PASSWORD, LocalDate.of(1990, 1, 1),
                List.of("penicillin")));

        assertTrue(response.roles().contains(UserRoles.PATIENT));
        verify(patientProfileService).createProfile(any(), any());
    }

    @Test
    void registerDoctor_success_assignsDoctorRoleAndSavesProfile() {
        when(passwordEncoder.encode(STRONG_PASSWORD)).thenReturn("hashed");
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        AuthResponse response = authService.registerDoctor(new RegisterDoctorRequest(
                "Dr. House", "house@example.com", "+201234567890", STRONG_PASSWORD, "bio",
                List.of("Cardiology"), new BigDecimal("250.00"),
                List.of(new CredentialInput("MD", "Johns Hopkins", 2010))));

        assertTrue(response.roles().contains(UserRoles.DOCTOR));
        verify(doctorProfileService).createProfile(any(), any());
    }

    @Test
    void registerClinicAdmin_success_assignsClinicAdminRoleAndSavesProfile() {
        when(passwordEncoder.encode(STRONG_PASSWORD)).thenReturn("hashed");
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        AuthResponse response = authService.registerClinicAdmin(new RegisterClinicAdminRequest(
                "Admin", "admin@clinic.com", "+201234567890", STRONG_PASSWORD, "FULL"));

        assertTrue(response.roles().contains(UserRoles.CLINIC_ADMIN));
        verify(clinicAdminProfileService).createProfile(any(), any());
    }

    @Test
    void registerAdmin_success_assignsAdminRoleAndSavesProfile() {
        when(passwordEncoder.encode(STRONG_PASSWORD)).thenReturn("hashed");
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        AuthResponse response = authService.registerAdmin(new RegisterAdminRequest(
                "Root", "root@example.com", "+201234567890", STRONG_PASSWORD, "OPS", "SUPER"));

        assertTrue(response.roles().contains(UserRoles.ADMIN));
        verify(adminProfileService).createProfile(any(), any());
    }

    // ---- duplicate handling ----

    @Test
    void registerPatient_duplicateEmail_throwsEmailAlreadyRegistered() {
        when(passwordEncoder.encode(STRONG_PASSWORD)).thenReturn("hashed");
        when(appUserRepository.save(any(AppUser.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "duplicate key value violates unique constraint \"users_email_key\""));

        assertThrows(EmailAlreadyRegisteredException.class, () -> authService.registerPatient(
                new RegisterPatientRequest("Jane", "dup@example.com", "+201234567890",
                        STRONG_PASSWORD, LocalDate.of(1990, 1, 1), List.of())));
    }

    @Test
    void registerPatient_duplicatePhone_throwsPhoneAlreadyRegistered() {
        when(passwordEncoder.encode(STRONG_PASSWORD)).thenReturn("hashed");
        when(appUserRepository.save(any(AppUser.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "duplicate key value violates unique constraint \"users_phone_key\""));

        assertThrows(PhoneAlreadyRegisteredException.class, () -> authService.registerPatient(
                new RegisterPatientRequest("Jane", "new@example.com", "+209999999999",
                        STRONG_PASSWORD, LocalDate.of(1990, 1, 1), List.of())));
    }

    // ---- refreshToken ----

    @Test
    void refreshToken_success_rotatesStoredTokenAndReturnsNewPair() {
        AppUser user = appUser(UserRoles.PATIENT);
        String presentedToken = "old-refresh-token";
        when(jwtService.extractUserId(presentedToken)).thenReturn(user.getId().toString());
        when(appUserRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(jwtService.isValid(presentedToken, user)).thenReturn(true);
        RefreshToken stored = new RefreshToken();
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        AuthResponse response = authService.refreshToken(new RefreshTokenRequest(presentedToken));

        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
        assertTrue(stored.isRevoked(), "the presented token's stored record should be revoked (rotation)");
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void refreshToken_malformedToken_throwsInvalidCredentials() {
        when(jwtService.extractUserId("garbage")).thenThrow(new MalformedJwtException("bad token"));

        assertThrows(InvalidCredentialsException.class,
                () -> authService.refreshToken(new RefreshTokenRequest("garbage")));
    }

    @Test
    void refreshToken_unknownUser_throwsInvalidCredentials() {
        UUID unknownId = UUID.randomUUID();
        when(jwtService.extractUserId("token")).thenReturn(unknownId.toString());
        when(appUserRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.refreshToken(new RefreshTokenRequest("token")));
    }

    @Test
    void refreshToken_notTrackedInStore_throwsInvalidCredentials() {
        AppUser user = appUser(UserRoles.PATIENT);
        when(jwtService.extractUserId("token")).thenReturn(user.getId().toString());
        when(appUserRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(jwtService.isValid("token", user)).thenReturn(true);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authService.refreshToken(new RefreshTokenRequest("token")));
    }

    @Test
    void refreshToken_alreadyRevoked_throwsInvalidCredentials_reuseDetection() {
        AppUser user = appUser(UserRoles.PATIENT);
        when(jwtService.extractUserId("reused-token")).thenReturn(user.getId().toString());
        when(appUserRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(jwtService.isValid("reused-token", user)).thenReturn(true);
        RefreshToken alreadyRotatedAway = new RefreshToken();
        alreadyRotatedAway.setRevoked(true);
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(alreadyRotatedAway));

        assertThrows(InvalidCredentialsException.class,
                () -> authService.refreshToken(new RefreshTokenRequest("reused-token")));
    }

    // ---- logout ----

    @Test
    void logout_revokesMatchingStoredToken() {
        RefreshToken stored = new RefreshToken();
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(stored));

        authService.logout(new RefreshTokenRequest("some-token"));

        assertTrue(stored.isRevoked());
    }

    @Test
    void logout_unknownToken_isIdempotent() {
        when(refreshTokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertDoesNotThrow(() -> authService.logout(new RefreshTokenRequest("unknown-token")));
    }
}