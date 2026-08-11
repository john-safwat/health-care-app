package com.elevate.health_care.auth.service;

import com.elevate.health_care.auth.dto.request.LoginRequest;
import com.elevate.health_care.auth.dto.request.SignupRequest;
import com.elevate.health_care.auth.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse signup(SignupRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(String refreshToken);
}
