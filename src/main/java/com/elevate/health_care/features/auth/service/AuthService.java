package com.elevate.health_care.features.auth.service;

import com.elevate.health_care.common.exception.EmailAlreadyRegisteredException;
import com.elevate.health_care.common.exception.InvalidCredentialsException;
import com.elevate.health_care.common.exception.PhoneAlreadyRegisteredException;
import com.elevate.health_care.features.admin.entity.AdminProfile;
import com.elevate.health_care.features.admin.entity.ClinicAdminProfile;
import com.elevate.health_care.features.admin.repository.AdminProfileRepository;
import com.elevate.health_care.features.admin.repository.ClinicAdminProfileRepository;
import com.elevate.health_care.features.auth.dto.AuthResponse;
import com.elevate.health_care.features.auth.dto.LoginRequest;
import com.elevate.health_care.features.auth.dto.RegisterAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterClinicAdminRequest;
import com.elevate.health_care.features.auth.dto.RegisterDoctorRequest;
import com.elevate.health_care.features.auth.dto.RegisterDoctorRequest.CredentialInput;
import com.elevate.health_care.features.auth.dto.RegisterPatientRequest;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.repository.AuthRepository;
import com.elevate.health_care.features.doctor.entity.Credential;
import com.elevate.health_care.features.doctor.entity.DoctorProfile;
import com.elevate.health_care.features.doctor.repository.DoctorProfileRepository;
import com.elevate.health_care.features.patient.entity.PatientProfile;
import com.elevate.health_care.features.patient.repository.PatientProfileRepository;
import java.util.EnumSet;
import java.util.List;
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
 * Authentication + registration service for all four roles.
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
 * <p>{@link #registerClinicAdmin} and {@link #registerAdmin} are built here but are <b>not
 * self-service</b>: once controllers exist, gate them behind
 * {@code @PreAuthorize("hasRole('ADMIN')")} so only an existing platform Admin can provision
 * ClinicAdmins/Admins. That gate is a controller-layer concern, deferred to the controllers pass.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthRepository appUserRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final ClinicAdminProfileRepository clinicAdminProfileRepository;
    private final AdminProfileRepository adminProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;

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

    // Not self-service: gate behind @PreAuthorize("hasRole('ADMIN')") in the controller (deferred).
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

    // Not self-service: gate behind @PreAuthorize("hasRole('ADMIN')") in the controller (deferred).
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

    private AuthResponse toAuthResponse(AppUser user) {
        return new AuthResponse(user.getId(), user.getEmail(), user.getName(), user.getRoles());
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