# Security

No auth (roles, JWT, `SecurityFilterChain`) has been implemented yet — this document currently covers only the logging/audit policy established alongside the application-level update-logging infrastructure. It will grow as `auth` and role/permission work land.

## PHI/PII in logs — golden rule

Never log a raw request/response body, a full entity, or any field containing a patient/clinician name, DOB, diagnosis, address, phone number, or national ID. Log identifiers (`patientId`) instead of the person. This applies to every log line at every level, including `debug`.

## Update-audit logging

`common/audit/UpdateAuditAspect.java` (see [01-project-overview.md](01-project-overview.md)) automatically logs every write (`create*`/`update*`/`patch*`/`save*`/`delete*`/`remove*`/`cancel*`) executed by any feature's `*ServiceImpl`. To stay compliant with the PHI rule above by construction, it logs only:

- the service class and method name
- call duration
- success/failure and, on failure, the exception type/message

It never logs method arguments or return values. **Do not modify the aspect to dump arguments/results** — if a feature needs richer audit detail (e.g. "which patient record changed"), log the numeric/UUID id explicitly and deliberately inside that service method, never as a blanket dump from the aspect.

Once authentication exists, the aspect should be extended to include the acting user's id (from `SecurityContextHolder`), completing the `createdBy`/`updatedBy`-style audit trail referenced in `CLAUDE.md` §11.

## Correlation IDs

`common/config/CorrelationIdFilter.java` assigns/propagates an `X-Correlation-Id` per request via MDC, present in every log line for that request (see [01-project-overview.md](01-project-overview.md)). This is infrastructure, not authentication — it carries no PHI and is safe to echo back to clients and to log at any level.

## Error responses — no leakage to the client

`common/exception_handler/HealthCareExceptionHandler.kt` (`@RestControllerAdvice`) maps every handled exception to the `ResponseUtils.Fail` envelope (`code` / `status` / `message` / optional `errors`). It follows the same PHI rule as logging:

- The **client-facing `message` is generic** — it never contains `exception.toString()`, a raw exception message, or a stack trace. The previous generic handler leaked `exception.toString()` and the request description into the body; that is no longer the case.
- The **detail is logged server-side only** (SLF4J, with the request path as an opaque identifier), never in the response body.
- Request paths logged carry only opaque resource identifiers, consistent with "no PHI in URLs" (`CLAUDE.md` §11).

> **Open tension with `CLAUDE.md` §10:** §10 mandates `ProblemDetail` (RFC 7807) as the error envelope produced from the global handler. `ResponseUtils.Fail` currently serves as both the success/fail wrapper and the error envelope, and carries no `timestamp`/`path` (the old `ErrorResponseDto` had both). Reconciling `ProblemDetail` vs. `Fail` is tracked as a follow-up in [2026-08-07_error-response-envelope.md](walkthroughs/2026-08-07_error-response-envelope.md).

## Known gaps (tracked, not yet addressed)

- No `SecurityFilterChain` / endpoint authorization yet — all endpoints are currently unsecured by default. Must be closed before any real feature ships (`CLAUDE.md` §11).
- No `createdBy`/`updatedBy` actor attribution yet — depends on auth existing first.
- No JWT exception handlers yet — the `ExpiredJwtException` / `JwtException` handlers were removed during the envelope refactor because the `io.jsonwebtoken` (`jjwt`) dependency is not on the classpath. Re-add when `auth` + the dependency land.
