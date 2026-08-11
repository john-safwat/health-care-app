package com.elevate.health_care.common.security;

import com.elevate.health_care.common.i18n.MessageKeys;
import com.elevate.health_care.common.respose.BaseResponseBody;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.RequestContextUtils;
import tools.jackson.databind.ObjectMapper;

/**
 * Returns the {@link BaseResponseBody} fail envelope for HTTP 401 when a request
 * reaches a protected endpoint without valid authentication. Spring Security's
 * default entry point writes an empty body; this one routes through the same
 * {@link MessageSource} as {@code HealthCareExceptionHandler} so the wire format
 * and localized message match the rest of the API ({@code CLAUDE.md} §10).
 *
 * <p>Only the request path is logged (never a header, body, or user identifier).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;
    private final MessageSource messageSource;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        var locale = RequestContextUtils.getLocale(request);
        var body = BaseResponseBody.fail(
                HttpStatus.UNAUTHORIZED,
                messageSource.getMessage(
                        MessageKeys.ERROR_UNAUTHORIZED,
                        null,
                        "Authentication failed.",
                        locale),
                null);
        log.warn("Unauthenticated access attempt on {}", request.getServletPath());
        writeResponse(response, HttpStatus.UNAUTHORIZED, body);
    }

    private void writeResponse(HttpServletResponse response, HttpStatus status,
                               BaseResponseBody<?> body) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
