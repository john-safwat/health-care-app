package com.elevate.health_care.features.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.auth.dto.AuthResponse;
import com.elevate.health_care.features.auth.dto.ForgotPasswordRequest;
import com.elevate.health_care.features.auth.dto.LoginRequest;
import com.elevate.health_care.features.auth.dto.RefreshTokenRequest;
import com.elevate.health_care.features.auth.dto.ResetPasswordRequest;
import com.elevate.health_care.features.auth.dto.VerifyOtpRequest;
import com.elevate.health_care.features.auth.dto.VerifyOtpResponse;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.auth.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasenames("classpath:i18n/messages", "classpath:i18n/ValidationMessages");
        messageSource.setDefaultEncoding("UTF-8");

        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);
        validator.afterPropertiesSet();

        AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
        localeResolver.setSupportedLocales(SupportedLocales.ALL);
        localeResolver.setDefaultLocale(SupportedLocales.DEFAULT);

        HealthCareExceptionHandler exceptionHandler = new HealthCareExceptionHandler(messageSource);

        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setValidator(validator)
                .setControllerAdvice(exceptionHandler)
                .setLocaleResolver(localeResolver)
                .build();
    }

    @Test
    void login_valid_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        when(authService.login(any(LoginRequest.class))).thenReturn(
                new AuthResponse(userId, "patient@example.com", "Patient", Set.of(UserRoles.PATIENT), "access-token", "refresh-token")
        );

        mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("patient@example.com", "Str0ng!Passw0rd"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.email").value("patient@example.com"));
    }

    @Test
    void logout_returns200OkWithEnvelope() throws Exception {
        mockMvc.perform(post("/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest("sample-refresh-token"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("Logged out successfully"));

        verify(authService).logout(any(RefreshTokenRequest.class));
    }

    @Test
    void forgotPassword_returns200OkWithEnvelope() throws Exception {
        mockMvc.perform(post("/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest("user@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(authService).forgotPassword(any(ForgotPasswordRequest.class));
    }

    @Test
    void verifyOtp_valid_returns200Ok() throws Exception {
        when(authService.verifyOtp(any(VerifyOtpRequest.class)))
                .thenReturn(new VerifyOtpResponse("reset-token-abc", 600));

        mockMvc.perform(post("/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyOtpRequest("user@example.com", "123456"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.resetToken").value("reset-token-abc"))
                .andExpect(jsonPath("$.data.expiresInSeconds").value(600));

        verify(authService).verifyOtp(any(VerifyOtpRequest.class));
    }

    @Test
    void verifyOtp_invalidOtpFormat_returns400BadRequest() throws Exception {
        mockMvc.perform(post("/v1/auth/verify-otp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new VerifyOtpRequest("user@example.com", "invalid-otp"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void resetPassword_valid_returns200Ok() throws Exception {
        mockMvc.perform(post("/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest(
                                "reset-token-abc", "NewStr0ng!Pass123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(authService).resetPassword(any(ResetPasswordRequest.class));
    }

    @Test
    void resetPassword_blankResetToken_returns400BadRequest() throws Exception {
        mockMvc.perform(post("/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest(
                                "", "NewStr0ng!Pass123"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400));
    }
}
