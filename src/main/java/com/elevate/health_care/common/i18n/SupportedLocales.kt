package com.elevate.health_care.common.i18n

import java.util.Locale

/**
 * Single source of truth for which locales the API responds in. Referenced by
 * [com.elevate.health_care.common.config.LocalizationConfig]'s LocaleResolver bean
 * and by tests — add a locale here (and a matching `i18n/messages_<lang>.properties`
 * bundle) rather than hardcoding a Locale elsewhere.
 */
object SupportedLocales {
    val ENGLISH: Locale = Locale.ENGLISH
    val ARABIC: Locale = Locale.forLanguageTag("ar")

    val DEFAULT: Locale = ENGLISH
    val ALL: List<Locale> = listOf(ENGLISH, ARABIC)
}
