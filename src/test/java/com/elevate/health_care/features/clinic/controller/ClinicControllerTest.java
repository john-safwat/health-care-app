package com.elevate.health_care.features.clinic.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.clinic.dto.AddressDto;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.dto.CreateClinicRequest;
import com.elevate.health_care.features.clinic.dto.DoctorAffiliationResponse;
import com.elevate.health_care.features.clinic.dto.UpdateClinicRequest;
import com.elevate.health_care.features.clinic.entity.AffiliationStatus;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import com.elevate.health_care.features.clinic.service.ClinicService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
class ClinicControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ClinicService clinicService;

    @BeforeEach
    void setUp() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);

        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);

        AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
        localeResolver.setDefaultLocale(SupportedLocales.DEFAULT);
        localeResolver.setSupportedLocales(SupportedLocales.ALL);

        mockMvc = MockMvcBuilders.standaloneSetup(new ClinicController(clinicService))
                .setValidator(validator)
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void createClinic_validRequest_returns201Created() throws Exception {
        UUID clinicId = UUID.randomUUID();
        ClinicResponse response = new ClinicResponse(
                clinicId,
                "Health City",
                new AddressDto("100 Main St", "Cairo", "Cairo", "11511", "Egypt", BigDecimal.valueOf(30.0), BigDecimal.valueOf(31.2)),
                "+201000000000",
                List.of("WiFi"),
                List.of(),
                List.of("Cardiology"),
                List.of(),
                BigDecimal.ZERO,
                ApprovalStatus.PENDING,
                "Africa/Cairo",
                Instant.now(),
                Instant.now()
        );

        when(clinicService.createClinic(any(CreateClinicRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/clinics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Health City",
                                  "phone": "+201000000000",
                                  "facilities": ["WiFi"],
                                  "specialties": ["Cardiology"],
                                  "timezone": "Africa/Cairo"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.id").value(clinicId.toString()))
                .andExpect(jsonPath("$.data.name").value("Health City"));
    }

    @Test
    void getClinic_returns200Ok() throws Exception {
        UUID clinicId = UUID.randomUUID();
        ClinicResponse response = new ClinicResponse(
                clinicId,
                "Public Clinic",
                null,
                null,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                BigDecimal.ZERO,
                ApprovalStatus.APPROVED,
                "UTC",
                Instant.now(),
                Instant.now()
        );

        when(clinicService.getClinicById(clinicId)).thenReturn(response);

        mockMvc.perform(get("/v1/clinics/{id}", clinicId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(clinicId.toString()))
                .andExpect(jsonPath("$.data.name").value("Public Clinic"));
    }

    @Test
    void getAffiliatedDoctors_returns200Ok() throws Exception {
        UUID clinicId = UUID.randomUUID();
        DoctorAffiliationResponse doctorAffiliation = new DoctorAffiliationResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Dr. John Doe",
                "john@example.com",
                clinicId,
                "Public Clinic",
                AffiliationStatus.ACTIVE,
                Instant.now(),
                Instant.now()
        );

        when(clinicService.listAffiliatedDoctors(clinicId)).thenReturn(List.of(doctorAffiliation));

        mockMvc.perform(get("/v1/clinics/{id}/doctors", clinicId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].doctorName").value("Dr. John Doe"))
                .andExpect(jsonPath("$.data[0].status").value("ACTIVE"));
    }
}
