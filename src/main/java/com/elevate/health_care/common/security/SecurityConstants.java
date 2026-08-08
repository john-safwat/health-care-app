package com.elevate.health_care.common.security;

import org.springframework.stereotype.Component;

@Component
public class SecurityConstants {

    public String[] publicApis() {
        return new String[]{
                "/main/hello",
                "/api-docs", "/api-docs/**", "/swagger-ui.html", "/swagger-ui/**"
        };
    }

}
