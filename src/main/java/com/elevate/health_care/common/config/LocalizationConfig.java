package com.elevate.health_care.common.config;

import com.elevate.health_care.common.i18n.SupportedLocales;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

/**
 * Resolves the response locale from the {@code Accept-Language} request header, restricted
 * to {@link SupportedLocales#ALL}. A custom bean (vs. the {@code spring.mvc.locale} property)
 * is needed because only the Java API exposes {@code setSupportedLocales}, which makes an
 * unsupported language tag (e.g. {@code fr}) fall back to {@link SupportedLocales#DEFAULT}
 * (English) deterministically instead of attempting an unknown locale lookup per request.
 */
@Configuration
public class LocalizationConfig {

    @Bean
    public LocaleResolver localeResolver() {
        AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
        // Default is English; an absent or unsupported Accept-Language header falls back to en.
        resolver.setDefaultLocale(SupportedLocales.DEFAULT);
        resolver.setSupportedLocales(SupportedLocales.ALL);
        return resolver;
    }
}
