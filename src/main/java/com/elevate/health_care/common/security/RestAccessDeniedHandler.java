package com.elevate.health_care.common.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Custom {@link AccessDeniedHandler} that routes filter-chain authorization rejections
 * to {@link com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler} via
 * {@link HandlerExceptionResolver} so every 403 response consistently returns the
 * {@link com.elevate.health_care.common.respose.BaseResponseBody} JSON envelope instead of an empty body.
 */
@Component
@RequiredArgsConstructor
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final HandlerExceptionResolver handlerExceptionResolver;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) {
        handlerExceptionResolver.resolveException(request, response, null, accessDeniedException);
    }
}
