package com.elevate.health_care.features.doctor.controller;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.auth.enitity.UserRoles;
import com.elevate.health_care.features.clinic.service.ClinicService;
import com.elevate.health_care.features.doctor.service.DoctorProfileService;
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
class DoctorProfileControllerTest {

    private MockMvc mockMvc;

    @Mock
    private DoctorProfileService doctorProfileService;

    @Mock
    private ClinicService clinicService;

    private AppUser mockPrincipal;

    @BeforeEach
    void setUp() {
        mockPrincipal = new AppUser();
        mockPrincipal.setId(UUID.randomUUID());
        mockPrincipal.setEmail("doctor@example.com");
        mockPrincipal.setName("Doctor Test");
        mockPrincipal.setRoles(EnumSet.of(UserRoles.DOCTOR));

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
                                          NativeWebRequest webRequest, org.springframework.web.bind.support.WebDataBinderFactory binderFactory) {
                return mockPrincipal;
            }
        };

        mockMvc = MockMvcBuilders.standaloneSetup(new DoctorProfileController(doctorProfileService, clinicService))
                .setCustomArgumentResolvers(authPrincipalResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .setLocaleResolver(localeResolver)
                .build();
    }

    @Test
    void removeCredential_returns200OkWithEnvelope() throws Exception {
        UUID credentialId = UUID.randomUUID();

        mockMvc.perform(delete("/v1/doctors/me/credentials/{credentialId}", credentialId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("Credential removed successfully"));

        verify(doctorProfileService).removeCredential(eq(mockPrincipal.getId()), eq(credentialId));
    }
}
