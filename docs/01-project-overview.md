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
