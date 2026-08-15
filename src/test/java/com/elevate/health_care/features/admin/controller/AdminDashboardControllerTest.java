package com.elevate.health_care.features.admin.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.admin.dto.DashboardStatsResponse;
import com.elevate.health_care.features.admin.dto.UserSummaryResponse;
import com.elevate.health_care.features.admin.service.AdminDashboardService;
import com.elevate.health_care.features.clinic.dto.ClinicResponse;
import com.elevate.health_care.features.clinic.entity.ApprovalStatus;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

@ExtendWith(MockitoExtension.class)
class AdminDashboardControllerTest {

    private MockMvc mockMvc;

    @Mock
    private AdminDashboardService adminDashboardService;

    @BeforeEach
    void setUp() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");

        AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
        localeResolver.setDefaultLocale(SupportedLocales.DEFAULT);
        localeResolver.setSupportedLocales(SupportedLocales.ALL);

        mockMvc = MockMvcBuilders.standaloneSetup(new AdminDashboardController(adminDashboardService))
                .setCustomArgumentResolvers(new org.springframework.data.web.PageableHandlerMethodArgumentResolver())
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void getDashboardStats_returns200Ok() throws Exception {
        DashboardStatsResponse stats = new DashboardStatsResponse(
                100L,
                20L,
                10L,
                2L,
                50L,
                30L,
                BigDecimal.valueOf(15000),
                Map.of(ReservationStatus.COMPLETED, 40L, ReservationStatus.CANCELLED, 10L)
        );

        when(adminDashboardService.getDashboardStats()).thenReturn(stats);

        mockMvc.perform(get("/v1/admins/dashboard/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalPatients").value(100))
                .andExpect(jsonPath("$.data.totalRevenue").value(15000));
    }

    @Test
    void listClinics_returns200Ok() throws Exception {
        UUID clinicId = UUID.randomUUID();
        ClinicResponse clinic = new ClinicResponse(
                clinicId,
                "Health First",
                null,
                "+201000000000",
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                BigDecimal.valueOf(4.5),
                ApprovalStatus.APPROVED,
                "UTC",
                Instant.now(),
                Instant.now()
        );

        when(adminDashboardService.listClinics(org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(clinic), org.springframework.data.domain.PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/v1/admins/clinics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content[0].id").value(clinicId.toString()));
    }

    @Test
    void approveClinic_returns200Ok() throws Exception {
        UUID clinicId = UUID.randomUUID();
        ClinicResponse clinic = new ClinicResponse(
                clinicId,
                "Health First",
                null,
                "+201000000000",
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                BigDecimal.valueOf(4.5),
                ApprovalStatus.APPROVED,
                "UTC",
                Instant.now(),
                Instant.now()
        );

        when(adminDashboardService.approveClinic(clinicId)).thenReturn(clinic);

        mockMvc.perform(patch("/v1/admins/clinics/{id}/approve", clinicId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.approvalStatus").value("APPROVED"));
    }

    @Test
    void listUsers_returns200Ok() throws Exception {
        UUID userId = UUID.randomUUID();
        UserSummaryResponse user = new UserSummaryResponse(
                userId,
                "John Admin",
                "admin@elevate.com",
                "+201000000000",
                "ROLE_ADMIN",
                Instant.now()
        );

        when(adminDashboardService.listUsers(org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(user), org.springframework.data.domain.PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/v1/admins/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content[0].id").value(userId.toString()));
    }

    @Test
    void moderateReview_returns200Ok() throws Exception {
        UUID reviewId = UUID.randomUUID();

        mockMvc.perform(delete("/v1/admins/reviews/{id}", reviewId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(adminDashboardService).moderateReview(reviewId);
    }
}
