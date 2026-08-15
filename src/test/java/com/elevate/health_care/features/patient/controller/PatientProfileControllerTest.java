package com.elevate.health_care.features.patient.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.patient.service.PatientProfileService;
import java.util.EnumSet;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.core.MethodParameter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

@ExtendWith(MockitoExtension.class)
class PatientProfileControllerTest {

    private MockMvc mockMvc;

    @Mock
    private PatientProfileService patientProfileService;

    private AppUser mockPrincipal;

    @BeforeEach
    void setUp() {
        mockPrincipal = new AppUser();
        mockPrincipal.setId(UUID.randomUUID());
        mockPrincipal.setEmail("patient@example.com");
        mockPrincipal.setName("Patient Test");
        mockPrincipal.setRoles(EnumSet.of(UserRoles.PATIENT));

        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");

        AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
        localeResolver.setSupportedLocales(SupportedLocales.ALL);
        localeResolver.setDefaultLocale(SupportedLocales.DEFAULT);

        HandlerMethodArgumentResolver authPrincipalResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class)
                        && parameter.getParameterType().isAssignableFrom(AppUser.class);
            }

            @Override
            public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                          NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                return mockPrincipal;
            }
        };

        mockMvc = MockMvcBuilders.standaloneSetup(new PatientProfileController(patientProfileService))
                .setCustomArgumentResolvers(authPrincipalResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .setLocaleResolver(localeResolver)
                .build();
    }

    @Test
    void removeDependent_returns200OkWithEnvelope() throws Exception {
        UUID dependentId = UUID.randomUUID();

        mockMvc.perform(delete("/v1/patients/me/dependents/{dependentId}", dependentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("Dependent removed successfully"));

        verify(patientProfileService).removeDependent(eq(mockPrincipal.getId()), eq(dependentId));
    }
}
