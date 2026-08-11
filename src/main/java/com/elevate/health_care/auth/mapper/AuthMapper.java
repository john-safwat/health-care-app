package com.elevate.health_care.auth.mapper;

import com.elevate.health_care.auth.entity.AppUser;
import com.elevate.health_care.auth.dto.response.AuthResponse;
import com.elevate.health_care.auth.dto.response.AuthUserResponse;
import org.springframework.stereotype.Component;

@Component
public class AuthMapper {

    public AuthResponse toAuthResponse(AppUser user, String accessToken, String refreshToken, long expiresIn) {
        return new AuthResponse(
                accessToken,
                refreshToken,
                "Bearer",
                expiresIn,
                new AuthUserResponse(user.getId(), user.getName(), user.getEmail(), user.getPhone(), user.getRoles()));
    }
}
