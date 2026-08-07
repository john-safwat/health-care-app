package com.elevate.health_care.common.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.Locale

class TranslationResolverTest {

    private val translations = mapOf("en" to "Cardiology", "ar" to "أمراض القلب")

    @Test
    fun `resolves the exact locale when present`() {
        assertEquals("أمراض القلب", TranslationResolver.resolve(translations, Locale.forLanguageTag("ar")))
    }

    @Test
    fun `falls back to the default locale when the requested locale is missing`() {
        assertEquals(
            "Cardiology",
            TranslationResolver.resolve(translations, Locale.FRENCH, defaultLocale = Locale.ENGLISH),
        )
    }

    @Test
    fun `returns null when neither the requested nor default locale is present`() {
        val partial = mapOf("ar" to "أمراض القلب")
        assertNull(TranslationResolver.resolve(partial, Locale.FRENCH, defaultLocale = Locale.ENGLISH))
    }
}
