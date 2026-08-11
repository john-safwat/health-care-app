package com.elevate.health_care.auth;

import com.elevate.health_care.auth.dto.AuthResponse;
import com.elevate.health_care.auth.dto.LoginRequest;
import com.elevate.health_care.auth.dto.SignupRequest;

public interface AuthService {

    AuthResponse signup(SignupRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(String refreshToken);
}
