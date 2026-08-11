package com.elevate.health_care.auth;

import com.elevate.health_care.auth.dto.AuthResponse;
import com.elevate.health_care.auth.dto.LoginRequest;
import com.elevate.health_care.auth.dto.SignupRequest;
import com.elevate.health_care.auth.mapper.AuthMapper;
import com.elevate.health_care.auth.repository.AuthRepository;
import com.elevate.health_care.common.exception.DuplicateResourceException;
import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.security.JWTService;
import io.jsonwebtoken.JwtException;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthRepository authRepository;
    private final AuthMapper authMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JWTService jwtService;

    @Override
    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = normalizeEmail(request.email());
        authRepository.findByEmail(email).ifPresent(user -> {
            throw new DuplicateResourceException(
                    MessageKeys.ERROR_EMAIL_ALREADY_REGISTERED, "Email is already registered.");
        });
        String phone = request.phone() == null ? null : request.phone().trim();
        if (phone != null && !phone.isBlank()) {
            String normalizedPhone = phone;
            authRepository.findByPhone(normalizedPhone).ifPresent(user -> {
                throw new DuplicateResourceException(
                        MessageKeys.ERROR_PHONE_ALREADY_REGISTERED, "Phone number is already registered.");
            });
        }

        AppUser user = new AppUser();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRoles(Set.of(UserRoles.PATIENT));

        AppUser saved;
        try {
            saved = authRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException(
                    MessageKeys.ERROR_ACCOUNT_ALREADY_EXISTS,
                    "An account with this email or phone already exists.");
        }
        log.info("Account created for user {}", saved.getId());
        return buildAuthResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password()));
        AppUser user = (AppUser) authentication.getPrincipal();
        log.info("User {} logged in", user.getId());
        return buildAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse refresh(String refreshToken) {
        String userId;
        try {
            userId = jwtService.extractUserId(refreshToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BadCredentialsException("Invalid refresh token");
        }

        AppUser user = authRepository.findById(UUID.fromString(userId))
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (!jwtService.isValid(refreshToken, user)) {
            throw new BadCredentialsException("Invalid or expired refresh token");
        }
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(AppUser user) {
        return authMapper.toAuthResponse(
                user,
                jwtService.generateToken(user),
                jwtService.generateRefreshToken(user.getId().toString()),
                jwtService.accessTokenExpiryMillis());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
