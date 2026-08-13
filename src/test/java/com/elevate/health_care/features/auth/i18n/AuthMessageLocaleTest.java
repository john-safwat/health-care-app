package com.elevate.health_care.features.auth.i18n;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler;
import com.elevate.health_care.common.i18n.SupportedLocales;
import com.elevate.health_care.features.auth.dto.LoginRequest;
import jakarta.validation.Valid;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

/**
 * Verifies Bean Validation messages resolve per the request's {@code Accept-Language}. This
 * uses a <em>standalone</em> {@link MockMvc} (no Spring Boot context) so the locale/validator
 * path is exercised in isolation — no security filter chain, no datasource. The same invalid
 * request returns the English text for {@code Accept-Language: en} and the Arabic text for
 * {@code Accept-Language: ar}, proving the {@code MessageSource} is wired into the validator
 * and that the locale is read from the request header.
 */
class AuthMessageLocaleTest {

    private MockMvc mockMvc;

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

        mockMvc = MockMvcBuilders.standaloneSetup(new TestLoginController())
                .setValidator(validator)
                .setLocaleResolver(localeResolver)
                .setControllerAdvice(new HealthCareExceptionHandler(messageSource))
                .build();
    }

    @Test
    void invalidLogin_englishHeader_returnsEnglishMessage() throws Exception {
        mockMvc.perform(post("/test/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"email\":\"\",\"password\":\"x\"}")
                        .header("Accept-Language", "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("Email is required."));
    }

    @Test
    void invalidLogin_arabicHeader_returnsArabicMessage() throws Exception {
        mockMvc.perform(post("/test/login")
                        .contentType(APPLICATION_JSON)
                        .content("{\"email\":\"\",\"password\":\"x\"}")
                        .header("Accept-Language", "ar"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").value("البريد الإلكتروني مطلوب."));
    }

    /** Test-only controller — not part of the production app. */
    @RestController
    @RequestMapping("/test/login")
    static class TestLoginController {
        @PostMapping
        public String login(@Valid @RequestBody LoginRequest request) {
            return "ok";
        }
    }
}