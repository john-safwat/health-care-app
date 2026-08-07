# Project Overview

Elevate Health Care backend — Spring Boot 4.1.0, Java 26, Maven. Group `com.elevate`, artifact `health_care`.

## Architecture baseline

Feature-sliced packages under `com.elevate.health_care`:

```
common/            cross-cutting code shared by every feature
├── config/        @Configuration classes + servlet filters
├── audit/         cross-cutting auditing (update-logging aspect)
├── exception/      (not yet created — add on first custom exception)
└── util/           (not yet created)
```

No feature packages (`patient`, `appointment`, `doctor`, `auth`, …) exist yet — this is a pre-feature scaffold.

## Cross-cutting infrastructure

### Correlation IDs

`common/config/CorrelationIdFilter.java` — a servlet filter (highest precedence) that reads/generates an `X-Correlation-Id` header per request and puts it in SLF4J's MDC under key `correlationId`, echoing it back on the response. Every log line emitted while handling a request carries this ID, so a single request can be traced across layers without correlating by timestamp.

### Update-audit logging

`common/audit/UpdateAuditAspect.java` — an AspectJ `@Around` aspect that automatically wraps every write method (`create*`, `update*`, `patch*`, `save*`, `delete*`, `remove*`, `cancel*`) on any `*ServiceImpl` class in any feature package. It logs, at `info` (or `warn` on failure):

- which service/method was invoked
- how long it took
- success or failure (with exception type/message on failure)

It deliberately never logs method arguments or return values, since those may carry PHI — see [04-security.md](04-security.md). This means every future feature's service layer gets write-operation logging for free, with no per-service boilerplate.

### Logging configuration

`src/main/resources/logback-spring.xml` defines a single readable pattern (`timestamp level [correlationId] logger : message`) used by both:

- a console appender (for local dev / `stdout` in any environment), and
- a rolling file appender writing to `logs/health-care.log` (20MB per file, daily rollover, 30-day/1GB retention) so update history is actually persisted and reviewable, not just visible while the process is running.

`logs/` is gitignored — it's runtime output, not source.

`logging.level.*` properties in `application-<profile>.properties` continue to override levels on top of this base config as usual.

## Dependencies added

- `spring-boot-starter-aspectj` — provides AspectJ support for `UpdateAuditAspect`. (Note: in Spring Boot 4.1.0 this replaced the older `spring-boot-starter-aop` artifact id.)

## Configuration profiles

See `application.properties` / `application-dev.properties` / `application-prod.properties`. No new profile-specific keys were introduced by the logging work — `logback-spring.xml` applies uniformly across profiles, and existing `logging.level.com.elevate.health_care` overrides in `application-prod.properties` still take effect.

## Deployment / Docker

The repo-root `Dockerfile` is a two-stage build:

1. **Build stage** — `eclipse-temurin:26-jdk-alpine`, runs `./mvnw clean package -DskipTests` to produce `target/health_care-*.jar`. Dependencies are resolved in a separate `dependency:go-offline` layer (before `src/` is copied in) so an unchanged `pom.xml` reuses Docker's layer cache across source-only rebuilds.
2. **Runtime stage** — `eclipse-temurin:26-jre-alpine`, copies only the built jar, runs as a non-root `spring` user, and defaults `SPRING_PROFILES_ACTIVE=prod`. Exposes `8022` (matches `server.port` in `application.properties`).

No secret is baked into the image. `DATABASE`, `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD` (consumed by `application-prod.properties`) must be supplied as container environment variables at `docker run` time — see `.env.example` for the full list. Build and run on the VPS with:

```bash
docker build -t health-care:latest .
docker run -d --name health-care -p 8022:8022 --env-file .env health-care:latest
```

`.dockerignore` excludes `target/`, `logs/`, `.git/`, `.idea/`, docs, and env files from the build context.
