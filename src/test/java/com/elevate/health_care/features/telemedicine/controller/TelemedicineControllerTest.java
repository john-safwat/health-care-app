package com.elevate.health_care.features.telemedicine.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.telemedicine.dto.SendMessageRequest;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineMessageResponse;
import com.elevate.health_care.features.telemedicine.dto.TelemedicineSessionResponse;
import com.elevate.health_care.features.telemedicine.entity.SessionStatus;
import com.elevate.health_care.features.telemedicine.service.TelemedicineService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

@ExtendWith(MockitoExtension.class)
class TelemedicineControllerTest {

    private MockMvc mockMvc;

    @Mock
    private TelemedicineService telemedicineService;

    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        AppUser principal = new AppUser();
        principal.setId(userId);
        principal.setName("Dr. Test");
        principal.setEmail("doctor@example.com");

        HandlerMethodArgumentResolver authPrincipalResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class)
                        && AppUser.class.isAssignableFrom(parameter.getParameterType());
            }

            @Override
            public Object resolveArgument(MethodParameter parameter,
                                          ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest,
                                          WebDataBinderFactory binderFactory) {
                return principal;
            }
        };

        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");

        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);

        AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
        localeResolver.setDefaultLocale(SupportedLocales.DEFAULT);
        localeResolver.setSupportedLocales(SupportedLocales.ALL);

        mockMvc = MockMvcBuilders.standaloneSetup(new TelemedicineController(telemedicineService))
                .setCustomArgumentResolvers(authPrincipalResolver, new org.springframework.data.web.PageableHandlerMethodArgumentResolver())
                .setValidator(validator)
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void getOrInitSession_returns200Ok() throws Exception {
        UUID reservationId = UUID.randomUUID();
        TelemedicineSessionResponse response = new TelemedicineSessionResponse(
                UUID.randomUUID(),
                reservationId,
                userId,
                "Dr. Test",
                UUID.randomUUID(),
                "Patient John",
                "room_123456",
                SessionStatus.SCHEDULED,
                null,
                null,
                Instant.now()
        );

        when(telemedicineService.getOrInitSession(userId, reservationId)).thenReturn(response);

        mockMvc.perform(get("/v1/telemedicine/sessions/reservation/{reservationId}", reservationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.roomId").value("room_123456"));
    }

    @Test
    void startSession_returns200Ok() throws Exception {
        UUID sessionId = UUID.randomUUID();
        TelemedicineSessionResponse response = new TelemedicineSessionResponse(
                sessionId,
                UUID.randomUUID(),
                userId,
                "Dr. Test",
                UUID.randomUUID(),
                "Patient John",
                "room_123456",
                SessionStatus.ACTIVE,
                Instant.now(),
                null,
                Instant.now()
        );

        when(telemedicineService.startSession(userId, sessionId)).thenReturn(response);

        mockMvc.perform(post("/v1/telemedicine/sessions/{id}/start", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.sessionStatus").value("ACTIVE"));
    }

    @Test
    void sendMessage_returns201Created() throws Exception {
        UUID sessionId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();

        TelemedicineMessageResponse response = new TelemedicineMessageResponse(
                messageId,
                sessionId,
                userId,
                "Dr. Test",
                "Please describe your symptoms",
                null,
                Instant.now(),
                false
        );

        when(telemedicineService.sendMessage(eq(userId), eq(sessionId), any(SendMessageRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/v1/telemedicine/sessions/{id}/messages", sessionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content": "Please describe your symptoms"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.content").value("Please describe your symptoms"));
    }

    @Test
    void listMessages_returns200Ok() throws Exception {
        UUID sessionId = UUID.randomUUID();
        TelemedicineMessageResponse response = new TelemedicineMessageResponse(
                UUID.randomUUID(),
                sessionId,
                userId,
                "Dr. Test",
                "Hello",
                null,
                Instant.now(),
                true
        );

        when(telemedicineService.listMessages(org.mockito.ArgumentMatchers.eq(userId), org.mockito.ArgumentMatchers.eq(sessionId), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(response), org.springframework.data.domain.PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/v1/telemedicine/sessions/{id}/messages", sessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content[0].content").value("Hello"));
    }
}
