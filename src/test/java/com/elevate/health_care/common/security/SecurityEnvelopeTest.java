package com.elevate.health_care.common.security;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.respose.BaseResponseBody;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.servlet.HandlerExceptionResolver;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@ExtendWith(MockitoExtension.class)
class SecurityEnvelopeTest {

    @Mock
    private HandlerExceptionResolver handlerExceptionResolver;

    private RestAuthenticationEntryPoint entryPoint;
    private RestAccessDeniedHandler accessDeniedHandler;
    private HealthCareExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        entryPoint = new RestAuthenticationEntryPoint(handlerExceptionResolver);
        accessDeniedHandler = new RestAccessDeniedHandler(handlerExceptionResolver);

        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");
        exceptionHandler = new HealthCareExceptionHandler(messageSource);
    }

    @Test
    void authenticationEntryPoint_delegatesToHandlerExceptionResolver() {
        HttpServletRequest request = new MockHttpServletRequest();
        HttpServletResponse response = new MockHttpServletResponse();
        AuthenticationException authEx = new BadCredentialsException("Unauthenticated");

        entryPoint.commence(request, response, authEx);

        verify(handlerExceptionResolver).resolveException(eq(request), eq(response), isNull(), eq(authEx));
    }

    @Test
    void accessDeniedHandler_delegatesToHandlerExceptionResolver() {
        HttpServletRequest request = new MockHttpServletRequest();
        HttpServletResponse response = new MockHttpServletResponse();
        AccessDeniedException accessDeniedEx = new AccessDeniedException("Forbidden");

        accessDeniedHandler.handle(request, response, accessDeniedEx);

        verify(handlerExceptionResolver).resolveException(eq(request), eq(response), isNull(), eq(accessDeniedEx));
    }

    @Test
    void exceptionHandler_mapsAuthenticationException_to401BaseResponseBodyEnvelope() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/patients/me");
        ServletWebRequest webRequest = new ServletWebRequest(request);
        AuthenticationException ex = new BadCredentialsException("Unauthenticated");

        ResponseEntity<BaseResponseBody<Object>> response = exceptionHandler.handleAuthenticationException(ex, webRequest, Locale.ENGLISH);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(401, response.getBody().code());
        assertEquals(HttpStatus.UNAUTHORIZED, response.getBody().status());
        assertEquals("Authentication failed.", response.getBody().message());
    }

    @Test
    void exceptionHandler_mapsAccessDeniedException_to403BaseResponseBodyEnvelope() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/clinic-admins/me");
        ServletWebRequest webRequest = new ServletWebRequest(request);
        AccessDeniedException ex = new AccessDeniedException("Access Denied");

        ResponseEntity<BaseResponseBody<Object>> response = exceptionHandler.handleAccessDeniedException(ex, webRequest, Locale.ENGLISH);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(403, response.getBody().code());
        assertEquals(HttpStatus.FORBIDDEN, response.getBody().status());
        assertEquals("Access denied: you don't have permission to access this resource.", response.getBody().message());
    }
}
