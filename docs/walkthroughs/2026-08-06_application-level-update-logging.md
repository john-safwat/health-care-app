# Application-level update logging

**Date:** 2026-08-06

## Summary

Added cross-cutting infrastructure so every write operation (create/update/delete) across the application is logged automatically, in a consistent and readable format, without any feature having to add logging by hand. Implemented as an AOP aspect targeting the `Controller → Service → Repository` layering already mandated by `CLAUDE.md` §6, plus a per-request correlation ID and a readable, persisted log format. This is infrastructure-only — no feature packages exist yet, so nothing is instrumented in practice until the first `*ServiceImpl` is written, at which point it picks the new class up automatically.

## Files changed

**`common/config/`**
- `CorrelationIdFilter.java` (new) — highest-precedence `OncePerRequestFilter` that assigns/propagates `X-Correlation-Id` into SLF4J MDC per request.

**`common/audit/`**
- `UpdateAuditAspect.java` (new) — `@Aspect` with an `@Around` pointcut matching `create*/update*/patch*/save*/delete*/remove*/cancel*` methods on any `*ServiceImpl` in any feature package. Logs method, duration, and success/failure — deliberately never arguments or return values (PHI safety).

**Build**
- `pom.xml` — added `spring-boot-starter-aspectj` (Spring Boot 4.1.0's replacement for the older `spring-boot-starter-aop` artifact id; the old id has no managed version in the 4.1.0 BOM).

**Logging config**
- `src/main/resources/logback-spring.xml` (new) — single readable pattern (`timestamp level [correlationId] logger : message`) shared by a console appender and a rolling file appender (`logs/health-care.log`, 20MB/file, daily rollover, 30-day/1GB retention).

**Other**
- `.gitignore` — added `logs/` (runtime output, not source).

## API changes

None. No endpoints were added, changed, or removed. `docs/03-api-reference.md` not touched (doesn't exist yet — no endpoints exist).

## Schema changes

None.

## Security impact

- Establishes the logging policy that every future service write is audited by class/method/duration/outcome, without PHI, per `CLAUDE.md` §11/§12. See `docs/04-security.md`.
- No roles/permissions/PHI-adjacent fields introduced — no feature/entity work happened here.

## Configuration

- New dependency: `spring-boot-starter-aspectj` (compile-time; no new env vars).
- New file: `logback-spring.xml` — applies to all profiles; existing `logging.level.*` properties in `application-<profile>.properties` still override as before.
- New runtime output directory `logs/` (gitignored, created on first run).

## Known limitations / follow-up

- The aspect currently has nothing to instrument — verify it actually picks up a real `*ServiceImpl` once the first feature (e.g. `patient`) is built, and extend the log line with the acting user id once auth exists.
- `HealthCareApplicationTests.contextLoads` fails in this sandbox because the Docker Compose–provisioned Postgres datasource isn't reachable during `mvn test` here; this is a pre-existing environmental condition (reproduces identically on the pre-change code) and not caused by this change.
