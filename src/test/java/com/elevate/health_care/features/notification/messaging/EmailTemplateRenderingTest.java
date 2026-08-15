package com.elevate.health_care.features.notification.messaging;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.MessageSourceAutoConfiguration;
import org.springframework.boot.thymeleaf.autoconfigure.ThymeleafAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.thymeleaf.ITemplateEngine;
import org.thymeleaf.context.Context;

/**
 * Renders every email template through the same auto-configured {@link ITemplateEngine}
 * Spring Boot wires in production (see EmailMessageSender), guarding against the
 * layout/content fragment composition silently failing and being swallowed by
 * EmailMessageSender's catch-all (as happened before the layout(content) fragment fix).
 */
class EmailTemplateRenderingTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ThymeleafAutoConfiguration.class, MessageSourceAutoConfiguration.class))
            .withPropertyValues(
                    "spring.messages.basename=i18n/messages",
                    "spring.messages.encoding=UTF-8",
                    "spring.messages.fallback-to-system-locale=false");

    @Test
    void loginAlert_rendersContentInsideLayout() {
        contextRunner.run(context -> {
            ITemplateEngine templateEngine = context.getBean(ITemplateEngine.class);

            Context thymeleafContext = new Context(Locale.ENGLISH);
            thymeleafContext.setVariable("subject", "Security alert: new login to your account");
            thymeleafContext.setVariable("body", "Hello John, you just signed in.");
            thymeleafContext.setVariable("name", "John");

            String html = templateEngine.process("email/login-alert", thymeleafContext);

            assertTrue(html.contains("Elevate Health Care"), "layout header missing");
            assertTrue(html.contains("New sign-in detected"), "content fragment was not inserted");
            assertTrue(html.contains("Hello John, you just signed in to your Elevate Health Care account."), "body message missing");
            assertTrue(html.contains("class=\"content\""), "layout content wrapper missing");
        });
    }

    @Test
    void otpCode_rendersContentInsideLayout() {
        contextRunner.run(context -> {
            ITemplateEngine templateEngine = context.getBean(ITemplateEngine.class);

            Context thymeleafContext = new Context(Locale.ENGLISH);
            thymeleafContext.setVariable("subject", "Your password reset code");
            thymeleafContext.setVariable("body", "Your code is 123456");
            thymeleafContext.setVariable("otpCode", "123456");
            thymeleafContext.setVariable("expiryMinutes", 10);

            String html = templateEngine.process("email/otp-code", thymeleafContext);

            assertTrue(html.contains("123456"), "OTP code missing");
            assertTrue(html.contains("Reset your password"), "content fragment was not inserted");
        });
    }

    @Test
    void welcome_rendersContentInsideLayout() {
        contextRunner.run(context -> {
            ITemplateEngine templateEngine = context.getBean(ITemplateEngine.class);

            Context thymeleafContext = new Context(Locale.ENGLISH);
            thymeleafContext.setVariable("subject", "Welcome to Elevate Health Care");
            thymeleafContext.setVariable("body", "Your account has been created successfully.");
            thymeleafContext.setVariable("name", "Jane");

            String html = templateEngine.process("email/welcome", thymeleafContext);

            assertTrue(html.contains("Welcome, Jane!"), "content fragment was not inserted");
        });
    }

    @Test
    void passwordResetSuccess_rendersContentInsideLayout() {
        contextRunner.run(context -> {
            ITemplateEngine templateEngine = context.getBean(ITemplateEngine.class);

            Context thymeleafContext = new Context(Locale.ENGLISH);
            thymeleafContext.setVariable("subject", "Your password was changed");
            thymeleafContext.setVariable("body", "Your password has been reset.");
            thymeleafContext.setVariable("name", "Jane");

            String html = templateEngine.process("email/password-reset-success", thymeleafContext);

            assertTrue(html.contains("Password changed successfully"), "content fragment was not inserted");
        });
    }

    @Test
    void loginAlert_arabicLocale_appliesRtlDirection() {
        contextRunner.run(context -> {
            ITemplateEngine templateEngine = context.getBean(ITemplateEngine.class);

            Context thymeleafContext = new Context(new Locale("ar"));
            thymeleafContext.setVariable("subject", "تنبيه أمني");
            thymeleafContext.setVariable("body", "تسجيل دخول جديد");
            thymeleafContext.setVariable("name", "John");

            String html = templateEngine.process("email/login-alert", thymeleafContext);

            assertTrue(html.contains("dir=\"rtl\""), "RTL direction missing for Arabic locale");
            assertTrue(html.contains("lang=\"ar\""), "lang attribute missing for Arabic locale");
        });
    }
}
