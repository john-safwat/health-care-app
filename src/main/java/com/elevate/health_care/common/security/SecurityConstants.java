package com.elevate.health_care.common.security;

import org.springframework.stereotype.Component;

@Component
public class SecurityConstants {

    public String[] publicApis() {
        return new String[]{
                "/main/hello",
                "/api-docs", "/api-docs/**", "/swagger.html", "/swagger-ui/**",
                "/v1/auth/login", "/v1/auth/refresh", "/v1/auth/logout",
                "/v1/auth/register/patient", "/v1/auth/register/doctor",
                "/v1/auth/forgot-password", "/v1/auth/verify-otp", "/v1/auth/reset-password"
        };
    }

}
