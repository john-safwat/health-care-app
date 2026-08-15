package com.elevate.health_care.features.payment.controller;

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
import com.elevate.health_care.features.payment.dto.CheckoutRequest;
import com.elevate.health_care.features.payment.dto.PaymentResponse;
import com.elevate.health_care.features.payment.entity.PaymentMethod;
import com.elevate.health_care.features.payment.entity.PaymentStatus;
import com.elevate.health_care.features.payment.service.PaymentService;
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
class PatientPaymentControllerTest {

    private MockMvc mockMvc;

    @Mock
    private PaymentService paymentService;

    private final UUID patientId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        AppUser principal = new AppUser();
        principal.setId(patientId);
        principal.setName("Patient Name");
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

        mockMvc = MockMvcBuilders.standaloneSetup(new PatientPaymentController(paymentService))
                .setCustomArgumentResolvers(authPrincipalResolver, new org.springframework.data.web.PageableHandlerMethodArgumentResolver())
                .setValidator(validator)
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void checkout_returns201Created() throws Exception {
        UUID reservationId = UUID.randomUUID();
        PaymentResponse response = new PaymentResponse(
                UUID.randomUUID(),
                reservationId,
                patientId,
                "Patient Name",
                BigDecimal.valueOf(300),
                "EGP",
                PaymentMethod.CREDIT_CARD,
                PaymentStatus.COMPLETED,
                "txn_123456",
                null,
                Instant.now(),
                Instant.now()
        );

        when(paymentService.checkout(eq(patientId), any(CheckoutRequest.class))).thenReturn(response);

        mockMvc.perform(post("/v1/patients/me/payments/checkout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reservationId": "%s",
                                  "paymentMethod": "CREDIT_CARD"
                                }
                                """.formatted(reservationId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(201))
                .andExpect(jsonPath("$.data.paymentStatus").value("COMPLETED"))
                .andExpect(jsonPath("$.data.amount").value(300));
    }

    @Test
    void getMyPayments_returns200Ok() throws Exception {
        PaymentResponse response = new PaymentResponse(
                UUID.randomUUID(),
                UUID.randomUUID(),
                patientId,
                "Patient Name",
                BigDecimal.valueOf(300),
                "EGP",
                PaymentMethod.CREDIT_CARD,
                PaymentStatus.COMPLETED,
                "txn_123456",
                null,
                Instant.now(),
                Instant.now()
        );

        when(paymentService.getMyPayments(org.mockito.ArgumentMatchers.eq(patientId), org.mockito.ArgumentMatchers.any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(response), org.springframework.data.domain.PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/v1/patients/me/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.content[0].amount").value(300));
    }
}
