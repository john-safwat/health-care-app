package com.elevate.health_care.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Custom {@link AuthenticationEntryPoint} that routes unauthenticated filter-chain rejections
 * (e.g. missing/invalid Bearer token hitting {@code .anyRequest().authenticated()}) to
 * {@link com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler} via
 * {@link HandlerExceptionResolver} so every 401 response consistently returns the
 * {@link com.elevate.health_care.common.respose.BaseResponseBody} JSON envelope instead of an empty body.
 */
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final HandlerExceptionResolver handlerExceptionResolver;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) {
        handlerExceptionResolver.resolveException(request, response, null, authException);
    }
}
