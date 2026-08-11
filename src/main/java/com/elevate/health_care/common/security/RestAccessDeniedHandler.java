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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.RequestContextUtils;
import tools.jackson.databind.ObjectMapper;

/**
 * Returns the {@link BaseResponseBody} fail envelope for HTTP 403 when an
 * authenticated principal reaches a resource it is not authorized for. Spring
 * Security's default handler writes an empty body; this one routes through the
 * same {@link MessageSource} as {@code HealthCareExceptionHandler} so the wire
 * format and localized message match the rest of the API ({@code CLAUDE.md} §10).
 *
 * <p>Only the request path is logged (never a header, body, or user identifier).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;
    private final MessageSource messageSource;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        var locale = RequestContextUtils.getLocale(request);
        var body = BaseResponseBody.fail(
                HttpStatus.FORBIDDEN,
                messageSource.getMessage(
                        MessageKeys.ERROR_FORBIDDEN,
                        null,
                        "Access denied: you don't have permission to access this resource.",
                        locale),
                null);
        log.warn("Access denied on {}", request.getServletPath());
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
