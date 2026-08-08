# Security

No auth (roles, JWT, `SecurityFilterChain`) has been implemented yet — this document currently covers the PHI-logging rule, the audit (`createdBy`/`updatedBy`) policy, and the error-response leakage rule. It will grow as `auth` and role/permission work land.

## PHI/PII in logs — golden rule

Never log a raw request/response body, a full entity, or any field containing a patient/clinician name, DOB, diagnosis, address, phone number, or national ID. Log identifiers (`patientId`) instead of the person. This applies to every log line at every level, including `debug`.

## Auditing (createdBy / updatedBy)

Spring Data JPA auditing (`@EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")` on `HealthCareApplication`, with `common/audit/AuditorAwareImpl.java` — see [01-project-overview.md](01-project-overview.md)) populates `createdAt`/`updatedAt` and, once auth exists, `createdBy`/`updatedBy` on entities that carry the annotations. `AuditorAwareImpl` currently returns the fixed string `"System User"` because no authenticated actor exists yet.

The earlier AOP `UpdateAuditAspect` write-logging aspect was removed in commit `7f9cbe3`; the JPA-auditing approach does **not** log method arguments or return values, so the PHI rule above holds by construction. If a feature needs richer audit detail (e.g. "which patient record changed"), log the numeric/UUID id explicitly and deliberately inside that service method — never as a blanket argument dump.

Once `auth` exists, `AuditorAwareImpl` should read the principal from `SecurityContextHolder` instead of returning `"System User"`, completing the `createdBy`/`updatedBy` audit trail referenced in `CLAUDE.md` §11.

## Correlation IDs (not currently implemented)

A correlation-id filter (`common/config/CorrelationIdFilter.java`) previously assigned/propagated an `X-Correlation-Id` per request via MDC; it carried no PHI and was safe to echo to clients and log at any level. It was removed in commit `7f9cbe3` (alongside the AOP audit aspect), so the `correlationId` placeholder in `logback-spring.xml` is currently unpopulated. Re-add a filter when request tracing is needed.

## Error responses — no leakage to the client

`common/exception_handler/HealthCareExceptionHandler.java` (`@RestControllerAdvice`) maps every handled exception to the `BaseResponseBody.Fail` envelope (`code` / `status` / `message` / optional `errors`). It follows the same PHI rule as logging:

- The **client-facing `message` is generic** — it never contains `exception.toString()`, a raw exception message, or a stack trace. The previous generic handler leaked `exception.toString()` and the request description into the body; that is no longer the case.
- The **detail is logged server-side only** (SLF4J, with the request path as an opaque identifier), never in the response body.
- Request paths logged carry only opaque resource identifiers, consistent with "no PHI in URLs" (`CLAUDE.md` §11).
- Since [05-localization.md](05-localization.md), the `message` is resolved per-request via `MessageSource` using the `Accept-Language` header (a non-PHI, non-identifying header). Translation only changes *which language* the same generic text is returned in — it does not add exception detail, and a missing/malformed message key falls back to the historical English string rather than failing the response.

> **Open tension with `CLAUDE.md` §10:** §10 mandates `ProblemDetail` (RFC 7807) as the error envelope produced from the global handler. `BaseResponseBody.Fail` currently serves as both the success/fail wrapper and the error envelope, and carries no `timestamp`/`path` (the old `ErrorResponseDto` had both). Reconciling `ProblemDetail` vs. `Fail` is tracked as a follow-up in [2026-08-07_error-response-envelope.md](walkthroughs/2026-08-07_error-response-envelope.md).

## Known gaps (tracked, not yet addressed)

- No `SecurityFilterChain` / endpoint authorization yet — all endpoints are currently unsecured by default. Must be closed before any real feature ships (`CLAUDE.md` §11).
- No real `createdBy`/`updatedBy` actor attribution yet — `AuditorAwareImpl` returns the fixed `"System User"` until auth exists; switch it to `SecurityContextHolder` once auth lands.
- No correlation-id propagation yet — `CorrelationIdFilter` was removed in commit `7f9cbe3`; the `correlationId` MDC placeholder is currently unpopulated.
- No JWT exception handlers yet — the `ExpiredJwtException` / `JwtException` handlers were removed during the envelope refactor because the `io.jsonwebtoken` (`jjwt`) dependency is not on the classpath. Re-add when `auth` + the dependency land.
