package com.elevate.health_care.features.availability.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.features.availability.dto.ClinicSearchCriteria;
import com.elevate.health_care.features.availability.dto.ClinicSearchResult;
import com.elevate.health_care.features.availability.dto.DoctorSearchCriteria;
import com.elevate.health_care.features.availability.dto.DoctorSearchResult;
import com.elevate.health_care.features.availability.service.SearchService;
import com.elevate.health_care.features.clinic.dto.AddressDto;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class SearchControllerTest {

    private MockMvc mockMvc;

    @Mock
    private SearchService searchService;

    @BeforeEach
    void setUp() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");

        mockMvc = MockMvcBuilders.standaloneSetup(new SearchController(searchService))
                .setCustomArgumentResolvers(new org.springframework.data.web.PageableHandlerMethodArgumentResolver())
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void searchDoctors_returns200Ok() throws Exception {
        UUID doctorId = UUID.randomUUID();
        DoctorSearchResult doc = new DoctorSearchResult(
                doctorId,
                "Dr. John Doe",
                "john@example.com",
                "+201000000000",
                "Cardiologist with 10 years experience",
                List.of("CARDIOLOGY"),
                BigDecimal.valueOf(500),
                List.of()
        );

        when(searchService.searchDoctors(any(DoctorSearchCriteria.class), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(doc), org.springframework.data.domain.PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/v1/search/doctors")
                        .param("specialty", "CARDIOLOGY")
                        .param("minPrice", "100")
                        .param("maxPrice", "600"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content[0].name").value("Dr. John Doe"))
                .andExpect(jsonPath("$.data.content[0].specialties[0]").value("CARDIOLOGY"));
    }

    @Test
    void searchClinics_returns200Ok() throws Exception {
        UUID clinicId = UUID.randomUUID();
        AddressDto address = new AddressDto("123 Main", "Cairo", "Cairo", "11511", "Egypt",
                BigDecimal.valueOf(30.0), BigDecimal.valueOf(31.0));
        ClinicSearchResult clinic = new ClinicSearchResult(
                clinicId,
                "Al-Shifa Clinic",
                address,
                "+201111111111",
                List.of("CARDIOLOGY", "PEDIATRICS"),
                List.of("WIFI", "PARKING"),
                BigDecimal.valueOf(4.8)
        );

        when(searchService.searchClinics(any(ClinicSearchCriteria.class), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(clinic), org.springframework.data.domain.PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/v1/search/clinics")
                        .param("city", "Cairo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content[0].name").value("Al-Shifa Clinic"))
                .andExpect(jsonPath("$.data.content[0].address.city").value("Cairo"));
    }
}
