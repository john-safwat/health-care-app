package com.elevate.health_care.common.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Wires the application {@link MessageSource} into Bean Validation so that
 * {@code message="{key}"} templates on request-DTO fields resolve from the i18n bundles
 * instead of Hibernate Validator's bundled messages. {@code setValidationMessageSource} makes
 * the validator build its interpolator over a {@code MessageSourceResourceBundleLocator}, and
 * Spring wraps that with a {@code LocaleContextMessageInterpolator} so each key resolves
 * against the current request locale (read from
 * {@link org.springframework.context.i18n.LocaleContextHolder}, populated by the
 * {@code LocaleResolver} bean in {@link LocalizationConfig} from the {@code Accept-Language}
 * header) — a single annotated DTO localises per request automatically (CLAUDE.md §9).
 *
 * <p>Also registers {@link PasswordPolicyProperties} so
 * {@link com.elevate.health_care.common.validation.SecurePasswordValidator} can read the
 * fail-open toggle.
 */
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(PasswordPolicyProperties.class)
public class ValidationConfig implements WebMvcConfigurer {

    private final MessageSource messageSource;

    @Override
    public org.springframework.validation.Validator getValidator() {
        LocalValidatorFactoryBean factory = new LocalValidatorFactoryBean();
        factory.setValidationMessageSource(messageSource);
        return factory;
    }
}