package com.elevate.health_care.auth.mapper;

import com.elevate.health_care.auth.dto.response.AuthResponse;
import com.elevate.health_care.auth.dto.response.AuthUserResponse;
import com.elevate.health_care.auth.entity.AppUser;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AuthMapper {

    @Mapping(target = "tokenType", constant = "Bearer")
    @Mapping(target = "user", source = "user")
    AuthResponse toAuthResponse(AppUser user, String accessToken, String refreshToken, long expiresIn);

    AuthUserResponse toUserResponse(AppUser user);
}
