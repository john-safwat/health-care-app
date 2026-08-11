package com.elevate.health_care.auth.controller;

import com.elevate.health_care.auth.dto.request.LoginRequest;
import com.elevate.health_care.auth.dto.request.RefreshTokenRequest;
import com.elevate.health_care.auth.dto.request.SignupRequest;
import com.elevate.health_care.auth.dto.response.AuthResponse;
import com.elevate.health_care.auth.service.AuthService;
import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.respose.BaseResponseBody;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "Registration, login and token refresh")
@RestController
@RequestMapping("/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final MessageSource messageSource;

    @Operation(summary = "Register a new PATIENT account", description = "Creates a patient account and returns an access + refresh token pair.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Account created"),
            @ApiResponse(responseCode = "400", description = "Validation failure"),
            @ApiResponse(responseCode = "409", description = "Email or phone already registered")
    })
    @PostMapping("/signup")
    public ResponseEntity<BaseResponseBody<AuthResponse>> signup(
            @Valid @RequestBody SignupRequest request, Locale locale) {
        AuthResponse response = authService.signup(request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.AUTH_SIGNUP_SUCCESS, null, locale),
                HttpStatus.CREATED));
    }

    @Operation(summary = "Authenticate with email and password")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Login successful"),
            @ApiResponse(responseCode = "400", description = "Validation failure"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials")
    })
    @PostMapping("/login")
    public ResponseEntity<BaseResponseBody<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request, Locale locale) {
        AuthResponse response = authService.login(request);
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.AUTH_LOGIN_SUCCESS, null, locale),
                HttpStatus.OK));
    }

    @Operation(summary = "Exchange a refresh token for a fresh access + refresh token pair")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Token refreshed"),
            @ApiResponse(responseCode = "400", description = "Validation failure"),
            @ApiResponse(responseCode = "401", description = "Invalid or expired refresh token")
    })
    @PostMapping("/refresh")
    public ResponseEntity<BaseResponseBody<AuthResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request, Locale locale) {
        AuthResponse response = authService.refresh(request.refreshToken());
        return BaseResponseBody.toResponseEntity(BaseResponseBody.success(
                response,
                messageSource.getMessage(MessageKeys.AUTH_REFRESH_SUCCESS, null, locale),
                HttpStatus.OK));
    }
}
