package com.elevate.health_care.features.review.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.review.dto.ReviewResponse;
import com.elevate.health_care.features.review.dto.ReviewSummaryResponse;
import com.elevate.health_care.features.review.service.ReviewService;
import java.time.Instant;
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
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

@ExtendWith(MockitoExtension.class)
class PublicReviewControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ReviewService reviewService;

    @BeforeEach
    void setUp() {
        ReloadableResourceBundleMessageSource messageSource = new ReloadableResourceBundleMessageSource();
        messageSource.setBasename("classpath:i18n/messages");
        messageSource.setDefaultEncoding("UTF-8");

        AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
        localeResolver.setDefaultLocale(SupportedLocales.DEFAULT);
        localeResolver.setSupportedLocales(SupportedLocales.ALL);

        mockMvc = MockMvcBuilders.standaloneSetup(new PublicReviewController(reviewService))
                .setCustomArgumentResolvers(new org.springframework.data.web.PageableHandlerMethodArgumentResolver())
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void getDoctorReviews_returns200Ok() throws Exception {
        UUID doctorId = UUID.randomUUID();
        ReviewResponse review = new ReviewResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Anonymous Patient",
                doctorId,
                "Dr. Smith",
                null,
                null,
                5,
                "Great",
                true,
                Instant.now()
        );

        ReviewSummaryResponse summary = new ReviewSummaryResponse(5.0, 1L,
                new org.springframework.data.domain.PageImpl<>(List.of(review), org.springframework.data.domain.PageRequest.of(0, 10), 1));

        when(reviewService.getDoctorReviews(org.mockito.ArgumentMatchers.eq(doctorId), org.mockito.ArgumentMatchers.any())).thenReturn(summary);

        mockMvc.perform(get("/v1/reviews/doctors/{doctorId}", doctorId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.averageRating").value(5.0))
                .andExpect(jsonPath("$.data.totalReviews").value(1))
                .andExpect(jsonPath("$.data.reviews.content[0].patientName").value("Anonymous Patient"));
    }

    @Test
    void getClinicReviews_returns200Ok() throws Exception {
        UUID clinicId = UUID.randomUUID();
        ReviewSummaryResponse summary = new ReviewSummaryResponse(0.0, 0L,
                new org.springframework.data.domain.PageImpl<>(List.of(), org.springframework.data.domain.PageRequest.of(0, 10), 0));

        when(reviewService.getClinicReviews(org.mockito.ArgumentMatchers.eq(clinicId), org.mockito.ArgumentMatchers.any())).thenReturn(summary);

        mockMvc.perform(get("/v1/reviews/clinics/{clinicId}", clinicId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalReviews").value(0));
    }
}
