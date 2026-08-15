package com.elevate.health_care.features.availability.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.auth.enitity.AppUser;
import com.elevate.health_care.features.availability.dto.CreateScheduleRequest;
import com.elevate.health_care.features.availability.dto.ScheduleResponse;
import com.elevate.health_care.features.availability.service.DoctorScheduleService;
import java.time.DayOfWeek;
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
class DoctorScheduleControllerTest {

    private MockMvc mockMvc;

    @Mock
    private DoctorScheduleService doctorScheduleService;

    private final UUID doctorId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        AppUser principal = new AppUser();
        principal.setId(doctorId);
        principal.setName("Dr. Test");
        principal.setEmail("drtest@example.com");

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
        messageSource.setFallbackToSystemLocale(false);

        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);

        AcceptHeaderLocaleResolver localeResolver = new AcceptHeaderLocaleResolver();
        localeResolver.setDefaultLocale(SupportedLocales.DEFAULT);
        localeResolver.setSupportedLocales(SupportedLocales.ALL);

        mockMvc = MockMvcBuilders.standaloneSetup(new DoctorScheduleController(doctorScheduleService))
                .setCustomArgumentResolvers(authPrincipalResolver)
                .setValidator(validator)
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void listMySchedules_returns200Ok() throws Exception {
        UUID scheduleId = UUID.randomUUID();
        ScheduleResponse response = new ScheduleResponse(
                scheduleId, doctorId, null, DayOfWeek.MONDAY,
                LocalTime.of(9, 0), LocalTime.of(17, 0), 30, true
        );

        when(doctorScheduleService.listDoctorSchedules(doctorId)).thenReturn(List.of(response));

        mockMvc.perform(get("/v1/doctors/me/schedules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].id").value(scheduleId.toString()));
    }

    @Test
    void createSchedule_returns201Created() throws Exception {
        UUID scheduleId = UUID.randomUUID();
        ScheduleResponse response = new ScheduleResponse(
                scheduleId, doctorId, null, DayOfWeek.TUESDAY,
                LocalTime.of(10, 0), LocalTime.of(18, 0), 30, true
        );

        when(doctorScheduleService.createSchedule(eq(doctorId), any(CreateScheduleRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/v1/doctors/me/schedules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dayOfWeek": "TUESDAY",
                                  "startTime": "10:00:00",
                                  "endTime": "18:00:00",
                                  "slotDurationMinutes": 30
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.dayOfWeek").value("TUESDAY"));
    }

    @Test
    void deleteSchedule_returns200OkWithEnvelope() throws Exception {
        UUID scheduleId = UUID.randomUUID();

        mockMvc.perform(delete("/v1/doctors/me/schedules/{id}", scheduleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("Schedule deleted successfully"));
    }
}
