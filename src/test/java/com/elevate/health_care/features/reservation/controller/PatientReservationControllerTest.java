package com.elevate.health_care.features.reservation.controller;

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
import com.elevate.health_care.features.reservation.dto.CreateReservationRequest;
import com.elevate.health_care.features.reservation.dto.ReservationResponse;
import com.elevate.health_care.features.reservation.entity.ReservationStatus;
import com.elevate.health_care.features.reservation.entity.ReservationType;
import com.elevate.health_care.features.reservation.service.ReservationService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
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
class PatientReservationControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ReservationService reservationService;

    private final UUID patientId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        AppUser principal = new AppUser();
        principal.setId(patientId);
        principal.setName("Patient Test");
        principal.setEmail("patient@example.com");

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

        mockMvc = MockMvcBuilders.standaloneSetup(new PatientReservationController(reservationService))
                .setCustomArgumentResolvers(authPrincipalResolver, new org.springframework.data.web.PageableHandlerMethodArgumentResolver())
                .setValidator(validator)
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void bookReservation_returns201Created() throws Exception {
        UUID reservationId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        LocalDate appDate = LocalDate.now().plusDays(3);

        ReservationResponse response = new ReservationResponse(
                reservationId,
                patientId,
                "Patient Test",
                "+201000000000",
                null,
                null,
                doctorId,
                "Dr. Smith",
                null,
                null,
                ReservationType.IN_PERSON,
                ReservationStatus.PENDING_CONFIRMATION,
                appDate,
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                BigDecimal.valueOf(300),
                "Consultation",
                null,
                null,
                Instant.now(),
                Instant.now()
        );

        when(reservationService.bookReservation(eq(patientId), any(CreateReservationRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/v1/patients/me/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "doctorId": "%s",
                                  "reservationType": "IN_PERSON",
                                  "appointmentDate": "%s",
                                  "startTime": "10:00:00",
                                  "endTime": "10:30:00",
                                  "notes": "Consultation"
                                }
                                """.formatted(doctorId, appDate)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.id").value(reservationId.toString()))
                .andExpect(jsonPath("$.data.status").value("PENDING_CONFIRMATION"));
    }

    @Test
    void listMyReservations_returns200Ok() throws Exception {
        UUID reservationId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();

        ReservationResponse response = new ReservationResponse(
                reservationId,
                patientId,
                "Patient Test",
                "+201000000000",
                null,
                null,
                doctorId,
                "Dr. Smith",
                null,
                null,
                ReservationType.IN_PERSON,
                ReservationStatus.PENDING_CONFIRMATION,
                LocalDate.now().plusDays(3),
                LocalTime.of(10, 0),
                LocalTime.of(10, 30),
                BigDecimal.valueOf(300),
                null,
                null,
                null,
                Instant.now(),
                Instant.now()
        );

        when(reservationService.listPatientReservations(org.mockito.ArgumentMatchers.eq(patientId), org.mockito.ArgumentMatchers.isNull(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(response), org.springframework.data.domain.PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/v1/patients/me/reservations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content[0].id").value(reservationId.toString()));
    }
}
