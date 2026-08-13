package com.elevate.health_care.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Toggle for {@link com.elevate.health_care.common.validation.SecurePasswordValidator}'s
 * behaviour when the HaveIBeenPwned lookup itself fails (network/timeout). Bound from
 * {@code app.password.pwned-check.fail-open} (default {@code true}).
 *
 * <p>{@code true} — fail <em>open</em>: log the failure and allow the password, so an HIBP
 * outage does not block registration. {@code false} — fail <em>closed</em>: reject the
 * password. A non-sensitive, profile-agnostic default, so it lives in
 * {@code application.properties} rather than an environment variable (CLAUDE.md §4).
 *
 * @param failOpen whether to allow a password when the HIBP check errors out
 */
@ConfigurationProperties(prefix = "app.password.pwned-check")
public record PasswordPolicyProperties(boolean failOpen) {
}