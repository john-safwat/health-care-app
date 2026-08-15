package com.elevate.health_care.features.admin.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.admin.dto.ClinicAdminProfileResponse;
import com.elevate.health_care.features.admin.dto.ClinicAdminProfileUpdateRequest;
import com.elevate.health_care.features.admin.service.ClinicAdminProfileService;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse;
import com.elevate.health_care.features.clinic.entity.AffiliationStatus;
import com.elevate.health_care.features.clinic.service.ClinicService;
import java.time.Instant;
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
class ClinicAdminControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ClinicAdminProfileService clinicAdminProfileService;

    @Mock
    private ClinicService clinicService;

    private AppUser mockPrincipal;

    @BeforeEach
    void setUp() {
        mockPrincipal = new AppUser();
        mockPrincipal.setId(UUID.randomUUID());
        mockPrincipal.setEmail("admin@clinic.com");
        mockPrincipal.setName("Clinic Admin");

        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);

        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);

        AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
        localeResolver.setDefaultLocale(SupportedLocales.DEFAULT);
        localeResolver.setSupportedLocales(SupportedLocales.ALL);

        HandlerMethodArgumentResolver principalResolver = new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return parameter.hasParameterAnnotation(AuthenticationPrincipal.class);
            }

            @Override
            public Object resolveArgument(
                    MethodParameter parameter,
                    ModelAndViewContainer mavContainer,
                    NativeWebRequest webRequest,
                    WebDataBinderFactory binderFactory) {
                return mockPrincipal;
            }
        };

        mockMvc = MockMvcBuilders.standaloneSetup(new ClinicAdminController(clinicAdminProfileService, clinicService))
                .setCustomArgumentResolvers(principalResolver)
                .setValidator(validator)
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void getMyProfile_returns200Ok() throws Exception {
        UUID clinicId = UUID.randomUUID();
        ClinicAdminProfileResponse response = new ClinicAdminProfileResponse(
                mockPrincipal.getId(),
                "Clinic Admin",
                "admin@clinic.com",
                "+201000000000",
                "MANAGER",
                clinicId
        );

        when(clinicAdminProfileService.getMyProfile(mockPrincipal.getId())).thenReturn(response);

        mockMvc.perform(get("/v1/clinic-admins/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.clinicId").value(clinicId.toString()))
                .andExpect(jsonPath("$.data.permissionsLevel").value("MANAGER"));
    }

    @Test
    void updateMyProfile_returns200Ok() throws Exception {
        ClinicAdminProfileResponse response = new ClinicAdminProfileResponse(
                mockPrincipal.getId(),
                "Clinic Admin",
                "admin@clinic.com",
                "+201000000000",
                "DIRECTOR",
                null
        );

        when(clinicAdminProfileService.updateMyProfile(eq(mockPrincipal.getId()), any(ClinicAdminProfileUpdateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(patch("/v1/clinic-admins/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "permissionsLevel": "DIRECTOR"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.permissionsLevel").value("DIRECTOR"));
    }

    @Test
    void inviteDoctor_returns201Created() throws Exception {
        UUID clinicId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();

        when(clinicAdminProfileService.getClinicId(mockPrincipal.getId())).thenReturn(clinicId);

        DoctorAffiliationResponse response = new DoctorAffiliationResponse(
                UUID.randomUUID(),
                doctorId,
                "Dr. Smith",
                "doctor@clinic.com",
                clinicId,
                "Health Clinic",
                AffiliationStatus.INVITED,
                Instant.now(),
                null
        );

        when(clinicService.inviteDoctor(clinicId, "doctor@clinic.com")).thenReturn(response);

        mockMvc.perform(post("/v1/clinic-admins/me/clinic/doctors/invite")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "doctorEmail": "doctor@clinic.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.status").value("INVITED"))
                .andExpect(jsonPath("$.data.doctorEmail").value("doctor@clinic.com"));
    }

    @Test
    void removeDoctor_returns200OkWithEnvelope() throws Exception {
        UUID clinicId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();

        when(clinicAdminProfileService.getClinicId(mockPrincipal.getId())).thenReturn(clinicId);

        mockMvc.perform(delete("/v1/clinic-admins/me/clinic/doctors/{doctorId}", doctorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("Doctor affiliation removed successfully"));

        verify(clinicService).removeDoctorFromRoster(clinicId, doctorId);
    }
}
