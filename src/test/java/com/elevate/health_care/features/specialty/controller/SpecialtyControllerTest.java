package com.elevate.health_care.features.specialty.controller;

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
import com.elevate.health_care.features.specialty.dto.CreateSpecialtyRequest;
import com.elevate.health_care.features.specialty.dto.SpecialtyDetailResponse;
import com.elevate.health_care.features.specialty.dto.SpecialtyResponse;
import com.elevate.health_care.features.specialty.dto.UpdateSpecialtyRequest;
import com.elevate.health_care.features.specialty.service.SpecialtyService;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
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
class SpecialtyControllerTest {

    private MockMvc mockMvc;

    @Mock
    private SpecialtyService specialtyService;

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

        mockMvc = MockMvcBuilders.standaloneSetup(new SpecialtyController(specialtyService))
                .setValidator(validator)
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void listActiveSpecialties_returns200Ok() throws Exception {
        UUID id = UUID.randomUUID();
        SpecialtyResponse response = new SpecialtyResponse(
                id, "CARDIOLOGY", "Cardiology", "Heart health", "https://icon.svg", true
        );

        when(specialtyService.listActiveSpecialties(any(Locale.class))).thenReturn(List.of(response));

        mockMvc.perform(get("/v1/specialties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].code").value("CARDIOLOGY"))
                .andExpect(jsonPath("$.data[0].name").value("Cardiology"));
    }

    @Test
    void getSpecialty_returns200Ok() throws Exception {
        UUID id = UUID.randomUUID();
        SpecialtyResponse response = new SpecialtyResponse(
                id, "DERMATOLOGY", "Dermatology", "Skin care", "https://icon.svg", true
        );

        when(specialtyService.getSpecialtyById(eq(id), any(Locale.class))).thenReturn(response);

        mockMvc.perform(get("/v1/specialties/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value(id.toString()))
                .andExpect(jsonPath("$.data.code").value("DERMATOLOGY"));
    }

    @Test
    void createSpecialty_returns201Created() throws Exception {
        UUID id = UUID.randomUUID();
        SpecialtyDetailResponse response = new SpecialtyDetailResponse(
                id,
                "NEUROLOGY",
                "Neurology",
                "المخ والأعصاب",
                "Brain and nerves",
                "المخ والأعصاب",
                "https://icon.svg",
                true,
                Instant.now(),
                Instant.now()
        );

        when(specialtyService.createSpecialty(any(CreateSpecialtyRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/specialties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "NEUROLOGY",
                                  "nameEn": "Neurology",
                                  "nameAr": "المخ والأعصاب",
                                  "descriptionEn": "Brain and nerves",
                                  "descriptionAr": "المخ والأعصاب",
                                  "iconUrl": "https://icon.svg",
                                  "isActive": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.code").value("NEUROLOGY"))
                .andExpect(jsonPath("$.data.nameEn").value("Neurology"));
    }

    @Test
    void updateSpecialty_returns200Ok() throws Exception {
        UUID id = UUID.randomUUID();
        SpecialtyDetailResponse response = new SpecialtyDetailResponse(
                id,
                "NEUROLOGY",
                "Neurology updated",
                "المخ والأعصاب",
                "Updated description",
                "المخ والأعصاب",
                "https://icon.svg",
                true,
                Instant.now(),
                Instant.now()
        );

        when(specialtyService.updateSpecialty(eq(id), any(UpdateSpecialtyRequest.class))).thenReturn(response);

        mockMvc.perform(patch("/v1/specialties/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nameEn": "Neurology updated",
                                  "descriptionEn": "Updated description"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.nameEn").value("Neurology updated"));
    }
}
