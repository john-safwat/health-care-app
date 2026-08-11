package com.elevate.health_care.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables Spring Data JPA auditing (populates {@code createdAt}/{@code updatedAt}/
 * {@code createdBy}/{@code updatedBy} on entities extending {@code BaseEntity}) using the
 * {@code auditorAwareImpl} bean (see {@code common/audit/AuditorAwareImpl.java}).
 * Extracted into its own {@code @Configuration} class per {@code CLAUDE.md} §14 — one
 * concern per config class rather than piling {@code @Enable* } annotations onto
 * {@code HealthCareApplication}.
 */
@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")
public class JpaAuditingConfig {
}
