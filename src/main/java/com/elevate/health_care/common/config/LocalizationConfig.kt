package com.elevate.health_care.common.config

import com.elevate.health_care.common.i18n.SupportedLocales
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.LocaleResolver
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver

/**
 * Resolves the response locale from the `Accept-Language` request header, restricted
 * to [SupportedLocales.ALL]. A custom bean (vs. the `spring.mvc.locale` property) is
 * needed because only the Java API exposes `setSupportedLocales`, which makes an
 * unsupported language tag (e.g. `fr`) fall back to [SupportedLocales.DEFAULT]
 * deterministically instead of attempting an unknown locale lookup per request.
 */
@Configuration
class LocalizationConfig {

    @Bean
    fun localeResolver(): LocaleResolver = AcceptHeaderLocaleResolver().apply {
        this.setDefaultLocale(SupportedLocales.DEFAULT)
        supportedLocales = SupportedLocales.ALL
    }
}
