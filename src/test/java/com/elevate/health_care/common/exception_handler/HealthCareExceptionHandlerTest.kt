package com.elevate.health_care.common.exception_handler

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.springframework.context.support.ResourceBundleMessageSource
import org.springframework.security.access.AccessDeniedException
import org.springframework.web.context.request.WebRequest
import java.util.Locale

/**
 * Exercises the real `i18n/messages*.properties` bundles (not a mocked
 * MessageSource) so a broken key or malformed properties file fails this test
 * rather than only surfacing at runtime.
 */
class HealthCareExceptionHandlerTest {

    private val messageSource = ResourceBundleMessageSource().apply {
        setBasename("i18n/messages")
        setDefaultEncoding("UTF-8")
    }

    private val handler = HealthCareExceptionHandler(messageSource)
    private val webRequest = mock(WebRequest::class.java)

    @Test
    fun `unexpected exception message is resolved per locale`() {
        val exception = RuntimeException("boom")

        assertEquals(
            "An unexpected error occurred.",
            handler.handleException(exception, webRequest, Locale.ENGLISH).body?.message,
        )
        assertEquals(
            "حدث خطأ غير متوقع.",
            handler.handleException(exception, webRequest, Locale.forLanguageTag("ar")).body?.message,
        )
    }

    @Test
    fun `access denied message is resolved per locale`() {
        val exception = AccessDeniedException("denied")

        assertEquals(
            "Access denied: you don't have permission to access this resource.",
            handler.handleAccessDeniedException(exception, webRequest, Locale.ENGLISH).body?.message,
        )
        assertEquals(
            "تم رفض الوصول: ليس لديك إذن بالوصول إلى هذا المورد.",
            handler.handleAccessDeniedException(exception, webRequest, Locale.forLanguageTag("ar")).body?.message,
        )
    }

    @Test
    fun `unsupported locale falls back to the default English bundle`() {
        val exception = RuntimeException("boom")

        assertEquals(
            "An unexpected error occurred.",
            handler.handleException(exception, webRequest, Locale.FRENCH).body?.message,
        )
    }
}
