package com.elevate.health_care;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Context-load smoke test. Boots the full application context against a real
 * Postgres via Testcontainers (same pattern as the auth integration tests) so
 * {@code mvnw verify} is self-contained: no {@code DATABASE_URL} /
 * {@code DATABASE_USERNAME} / {@code DATABASE_PASSWORD} env vars and no local
 * Docker Compose instance required — only a running Docker daemon. A throwaway
 * JWT signing key is injected via {@code @SpringBootTest} properties (test-only;
 * the real key comes from the {@code JWT_SECRET} environment variable per
 * {@code CLAUDE.md} §4).
 */
@Testcontainers
@SpringBootTest(properties = {
        "spring.docker.compose.enabled=false",
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "jwt.token.expiry.time=3600000",
        "jwt.refresh.token.expiry.time=604800000",
        "medical.history.encryption.key=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
})
class HealthCareApplicationTests {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void contextLoads() {
    }

}
