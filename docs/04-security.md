# Security

## Authentication (JWT)

`auth` now exists as a feature package (`auth/`): `AppUser` (`@Entity`, implements `UserDetails`), `UserRoles` (`PATIENT`, `DOCTOR`, `CLINIC_ADMIN`, `ADMIN`), and `AuthRepository`. The security plumbing lives in `common/security/`:

- **`JWTService`** — issues/parses HMAC-signed JWTs via `jjwt` (`io.jsonwebtoken`, added to `pom.xml`). `jwt.secret`, `jwt.token.expiry.time`, `jwt.refresh.token.expiry.time` are sourced from `${JWT_SECRET}` / `${JWT_TOKEN_EXPIRY_TIME}` / `${JWT_REFRESH_TOKEN_EXPIRY_TIME}` (`CLAUDE.md` §4 — no hardcoded secrets). Access tokens carry `id`/`name`/`email`/`roles` claims; refresh tokens carry only `id`.
- **`AppAuthenticationProvider`** — verifies email + password (`BCryptPasswordEncoder`) against `AuthRepository` and returns an `Authentication` whose principal is the `AppUser` entity (not just the email), so downstream code can rely on a consistent principal type whether it came from a fresh login or a validated bearer token.
- **`JWTAuthFilter`** — a `OncePerRequestFilter` that extracts a `Bearer` token, validates it against the looked-up `AppUser`, and populates `SecurityContextHolder`. It is explicitly wired into the chain via `SecurityConfig`'s `.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)` — a bare `@Component` filter is **not** sufficient here, because Spring Boot would otherwise auto-register it as a generic servlet filter that runs *after* Spring Security's own `FilterChainProxy`, meaning a valid token would never reach `SecurityContextHolder` before the authorization check ran.
- **`SecurityConfig`** — `.anyRequest().authenticated()` for everything except `SecurityConstants.publicApis()`; stateless sessions; CSRF disabled (stateless bearer-token posture, `CLAUDE.md` §11).

`AppUser.roles` is mapped with `@ElementCollection` + `@CollectionTable(name = "user_roles")` (fetched `EAGER` — roles back `getAuthorities()`, which the filter chain reads outside any `@Transactional` boundary, so `LAZY` risks a `LazyInitializationException`).

**Not yet built:** no `AuthController` (register/login/refresh endpoints), so `AuthenticationManager`/`JWTService.generateToken` have no caller yet; no JWT-specific exception handling (see Known gaps below — an expired/malformed token currently surfaces as a 500, not a 401); no JSON `AuthenticationEntryPoint` for filter-level 401s (see "Filter-level 401" below).

## PHI/PII in logs — golden rule

Never log a raw request/response body, a full entity, or any field containing a patient/clinician name, DOB, diagnosis, address, phone number, or national ID. Log identifiers (`patientId`) instead of the person. This applies to every log line at every level, including `debug`.

## Auditing (createdBy / updatedBy)

Spring Data JPA auditing (`@EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")` on `common/config/JpaAuditingConfig.java`, with `common/audit/AuditorAwareImpl.java` — see [01-project-overview.md](01-project-overview.md)) populates `createdAt`/`updatedAt` and, once auth exists, `createdBy`/`updatedBy` on entities that carry the annotations. `AuditorAwareImpl` currently returns the fixed string `"System User"` because no authenticated actor exists yet.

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

**Filter-level 401 — currently unfixed.** Spring Security's `ExceptionTranslationFilter` rejects unauthenticated requests before they reach MVC's exception resolver, so the `@ExceptionHandler(AuthenticationException.class)` method in `HealthCareExceptionHandler` does **not** fire for those rejections — today that means Spring's default empty-body 401 (`WWW-Authenticate: Basic realm="Realm"`), not the project's `BaseResponseBody.Fail` envelope. A `common/security/RestAuthenticationEntryPoint.java` implementing `AuthenticationEntryPoint`, wired into `SecurityConfig` via `.exceptionHandling(ex -> ex.authenticationEntryPoint(...))`, would close this gap by writing the envelope directly to the `HttpServletResponse` — **this class does not exist yet**; an earlier walkthrough ([2026-08-08_rest-401-entry-point.md](walkthroughs/2026-08-08_rest-401-entry-point.md)) documented it as built, but the file was never committed and the `SecurityConfig` that landed instead is the JWT-auth version described above. The handler-level `@ExceptionHandler(AuthenticationException.class)` is still useful and is left in place: it covers the rarer case where a `@PreAuthorize`-protected method throws an `AuthenticationException` directly and the request does reach MVC. The 403 case (`AccessDeniedException`) has the same filter-bypass issue and is likewise **not** routed through a custom `AccessDeniedHandler`.

> **Open tension with `CLAUDE.md` §10:** §10 mandates `ProblemDetail` (RFC 7807) as the error envelope produced from the global handler. `BaseResponseBody.Fail` currently serves as both the success/fail wrapper and the error envelope, and carries no `timestamp`/`path` (the old `ErrorResponseDto` had both). Reconciling `ProblemDetail` vs. `Fail` is tracked as a follow-up in [2026-08-07_error-response-envelope.md](walkthroughs/2026-08-07_error-response-envelope.md).

## Known gaps (tracked, not yet addressed)

- `SecurityFilterChain` now requires authentication (`.anyRequest().authenticated()`) for everything except `SecurityConstants.publicApis()` — `auth` has landed, but only the JWT validation plumbing; no `AuthController` exists yet to actually issue tokens (register/login/refresh).
- No `RestAuthenticationEntryPoint` / `AccessDeniedHandler` — filter-level 401s and 403s still use Spring's default (empty body, no JSON envelope) instead of `BaseResponseBody.Fail`. See "Filter-level 401" above.
- No JWT-specific exception handling — `jjwt` (`io.jsonwebtoken`) is now on the classpath (`pom.xml`), but `HealthCareExceptionHandler` has no handler for `ExpiredJwtException` / `JwtException` / `SignatureException`. `JWTAuthFilter` currently routes any exception from token parsing through `HandlerExceptionResolver`, which falls through to the generic `@ExceptionHandler(Exception.class)` — **an expired or tampered token today returns `500`, not `401`.**
- No real `createdBy`/`updatedBy` actor attribution yet — `AuditorAwareImpl` returns the fixed `"System User"` until it reads `SecurityContextHolder`, which is now populated by `JWTAuthFilter` for authenticated requests — wiring `AuditorAwareImpl` to it is the remaining step.
- No correlation-id propagation yet — `CorrelationIdFilter` was removed in commit `7f9cbe3`; the `correlationId` MDC placeholder is currently unpopulated.
