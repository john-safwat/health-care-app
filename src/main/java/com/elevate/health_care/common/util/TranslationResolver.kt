package com.elevate.health_care.common.util

import com.elevate.health_care.common.i18n.SupportedLocales
import java.util.Locale

/**
 * Generic locale-with-fallback lookup for future domain-data translations (e.g. an
 * entity's locale-suffixed columns - `nameEn`/`nameAr` - assembled into a
 * `Map<String, String>` by language tag at mapping time). See docs/05-localization.md
 * for the recommended entity shape this is meant to be used with.
 */
object TranslationResolver {
    fun <T> resolve(
        translations: Map<String, T>,
        locale: Locale,
        defaultLocale: Locale = SupportedLocales.DEFAULT,
    ): T? = translations[locale.language] ?: translations[defaultLocale.language]
}
