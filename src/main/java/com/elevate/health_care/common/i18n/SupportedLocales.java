package com.elevate.health_care.common.i18n;

import java.util.List;
import java.util.Locale;

/**
 * Single source of truth for which locales the API responds in. Referenced by
 * {@code com.elevate.health_care.common.config.LocalizationConfig}'s
 * {@code LocaleResolver} bean and by tests — add a locale here (and a matching
 * {@code i18n/messages_<lang>.properties} bundle) rather than hardcoding a
 * {@link Locale} elsewhere.
 */
public final class SupportedLocales {

    public static final Locale ENGLISH = Locale.ENGLISH;
    public static final Locale ARABIC = Locale.forLanguageTag("ar");

    public static final Locale DEFAULT = ENGLISH;
    public static final List<Locale> ALL = List.of(ENGLISH, ARABIC);

    private SupportedLocales() {
        // not instantiable
    }
}
