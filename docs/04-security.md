# Security

## Authentication (JWT)

`auth` now exists as a feature package (`auth/`): `AppUser` (`@Entity`, implements `UserDetails`), `UserRoles` (`PATIENT`, `DOCTOR`, `CLINIC_ADMIN`, `ADMIN`), and `AuthRepository`. The security plumbing lives in `common/security/`:

- **`JWTService`** — issues/parses HMAC-signed JWTs via `jjwt` (`io.jsonwebtoken`, added to `pom.xml`). `jwt.secret`, `jwt.token.expiry.time`, `jwt.refresh.token.expiry.time` are sourced from `${JWT_SECRET}` / `${JWT_TOKEN_EXPIRY_TIME}` / `${JWT_REFRESH_TOKEN_EXPIRY_TIME}` (`CLAUDE.md` §4 — no hardcoded secrets). Access tokens carry `id`/`name`/`email`/`roles`/`type=access` claims; refresh tokens carry only `id`/`type=refresh`. The `type` claim is enforced by the refresh flow — a valid **access token is rejected by `/v1/auth/refresh`** (they are no longer interchangeable).
- **`AppAuthenticationProvider`** — verifies email + password (`BCryptPasswordEncoder`) against `AuthRepository` and returns an `Authentication` whose principal is the `AppUser` entity (not just the email), so downstream code can rely on a consistent principal type whether it came from a fresh login or a validated bearer token.
- **`JWTAuthFilter`** — a `OncePerRequestFilter` that extracts a `Bearer` token, validates it against the looked-up `AppUser`, and populates `SecurityContextHolder`. It is explicitly wired into the chain via `SecurityConfig`'s `.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)` — a bare `@Component` filter is **not** sufficient here, because Spring Boot would otherwise auto-register it as a generic servlet filter that runs *after* Spring Security's own `FilterChainProxy`, meaning a valid token would never reach `SecurityContextHolder` before the authorization check ran.
- **`SecurityConfig`** — `.anyRequest().authenticated()` for everything except `SecurityConstants.publicApis()`; stateless sessions; CSRF disabled (stateless bearer-token posture, `CLAUDE.md` §11).

`AppUser.roles` is mapped with `@ElementCollection` + `@CollectionTable(name = "user_roles")` (fetched `EAGER` — roles back `getAuthorities()`, which the filter chain reads outside any `@Transactional` boundary, so `LAZY` risks a `LazyInitializationException`). `getAuthorities()` exposes each role as a `ROLE_`-prefixed `GrantedAuthority` (`ROLE_PATIENT`, …) so method-level `hasRole('DOCTOR')` / `hasRole('ADMIN')` checks (`CLAUDE.md` §11) match once `@PreAuthorize` rules are introduced.

**Now built:** `AuthController` + `AuthService` expose `POST /v1/auth/signup`, `POST /v1/auth/login`, and `POST /v1/auth/refresh` (all public via `SecurityConstants.publicApis()` — the refresh token itself is the credential). Self-signup is **`PATIENT` only**: `SignupRequest` has no `role` field and the service always creates a `PATIENT` account, so a caller can never self-assign `DOCTOR`/`CLINIC_ADMIN`/`ADMIN` (privilege escalation). Signup validates email/phone uniqueness (`DuplicateResourceException` → `409`); login delegates to `AuthenticationManager` → `AppAuthenticationProvider` (unknown email / wrong password → `401`); refresh validates the token against the reloaded user and issues a fresh pair (stateless rotation). Emails are normalized to lowercase on signup and login lookup, so authentication is case-insensitive. See [03-api-reference.md](03-api-reference.md). Logout, reset-password, and MFA remain deferred.

**Reserved-word `"user"` table:** `AppUser` maps `@Table(name = "\"user\"")` — Hibernate must quote the table name in generated SQL, because PostgreSQL treats the unquoted `user` token as the keyword, not the table (`select ... from user` fails at runtime even though `ddl-auto=validate` passes, since schema validation looks up the table name through the metadata catalog). Flyway created the table as `"user"`; the entity-level quoting is what makes queries (`findByEmail`, signup inserts) work.

## PHI/PII in logs — golden rule

Never log a raw request/response body, a full entity, or any field containing a patient/clinician name, DOB, diagnosis, address, phone number, or national ID. Log identifiers (`patientId`) instead of the person. This applies to every log line at every level, including `debug`.

## Patient profile — encryption at rest & self-only access

The `patient` feature (`/v1/patients/me`) introduces PHI-adjacent fields (DOB, gender, address, insurance details, free-text medical history). Two controls address `CLAUDE.md` §11:

- **Field-level encryption at rest.** `medical_history` is encrypted with AES-256-GCM by `patient/crypto/AesGcmTextEncryptor` (`patient/crypto/MedicalHistoryAttributeConverter` applies it only to that one column — never auto-applied to other `String` columns). Wire format is `base64(iv || ciphertext)` with a fresh random 12-byte IV and a 128-bit tag per write, so no plaintext ever touches the database and no ciphertext state needs to survive between reads. The key is the `MEDICAL_HISTORY_ENCRYPTION_KEY` env var (`medical.history.encryption.key`, Base64-encoded 32 bytes) — no key material is hardcoded or committed (`CLAUDE.md` §4), and a missing/malformed key **fails the app at boot** (constructor check) rather than silently degrading to plaintext. The converter is a Spring bean and is picked up by Hibernate for `@Convert`-annotated columns only.
- **Self-only, principal-scoped access.** `PatientServiceImpl` derives the caller entirely from `SecurityContextHolder` (`AppUser` principal) and never accepts a user id or profile id from the request path/payload — so a patient cannot read or write another account's profile regardless of any id in a URL (`CLAUDE.md` §11). The endpoints require a valid Bearer token (nothing on `/v1/patients/*` is in `SecurityConstants.publicApis()`). No role gate exists yet — any authenticated user can call `/v1/patients/me`, but a non-`PATIENT` account has no profile row and gets `404` (`EntityNotFoundException` → `NOT_FOUND`, handler in `HealthCareExceptionHandler`). Once `DOCTOR`/`ADMIN` accounts exist, decide whether `/v1/patients/me` needs a `hasRole('PATIENT')` guard or stays principal-scoped.
- **No PHI in logs or URLs.** The controller/service log only opaque ids (`Patient profile {} updated`); response bodies containing medical history are never logged. `/v1/patients/me` carries no identifier in the path or query string.

## Auditing (createdBy / updatedBy)

Spring Data JPA auditing (`@EnableJpaAuditing(auditorAwareRef = "auditorAwareImpl")` on `common/config/JpaAuditingConfig.java`, with `common/audit/AuditorAwareImpl.java` — see [01-project-overview.md](01-project-overview.md)) populates `createdAt`/`updatedAt`/`createdBy`/`updatedBy` on entities that carry the annotations. `AuditorAwareImpl` reads the authenticated principal from `SecurityContextHolder` through Spring Security's `UserDetails` contract (not the concrete `auth.entity.AppUser`, keeping `common/` free of feature imports per `CLAUDE.md` §1) and records the actor's login identifier (the email) as `createdBy`/`updatedBy`; unauthenticated writes — e.g. self-signup, where no principal exists yet — fall back to `"System User"`, which is why `created_by` stays `NOT NULL`.

The earlier AOP `UpdateAuditAspect` write-logging aspect was removed in commit `7f9cbe3`; the JPA-auditing approach does **not** log method arguments or return values, so the PHI rule above holds by construction. If a feature needs richer audit detail (e.g. "which patient record changed"), log the numeric/UUID id explicitly and deliberately inside that service method — never as a blanket argument dump.

## Correlation IDs (not currently implemented)

A correlation-id filter (`common/config/CorrelationIdFilter.java`) previously assigned/propagated an `X-Correlation-Id` per request via MDC; it carried no PHI and was safe to echo to clients and log at any level. It was removed in commit `7f9cbe3` (alongside the AOP audit aspect), so the `correlationId` placeholder in `logback-spring.xml` is currently unpopulated. Re-add a filter when request tracing is needed.

## Error responses — no leakage to the client

`common/exception_handler/HealthCareExceptionHandler.java` (`@RestControllerAdvice`) maps every handled exception to the `BaseResponseBody.Fail` envelope (`code` / `status` / `message` / optional `errors`). It follows the same PHI rule as logging:

- The **client-facing `message` is generic** — it never contains `exception.toString()`, a raw exception message, or a stack trace. The previous generic handler leaked `exception.toString()` and the request description into the body; that is no longer the case.
- The **detail is logged server-side only** (SLF4J, with the request path as an opaque identifier), never in the response body.
- Request paths logged carry only opaque resource identifiers, consistent with "no PHI in URLs" (`CLAUDE.md` §11).
- Since [05-localization.md](05-localization.md), the `message` is resolved per-request via `MessageSource` using the `Accept-Language` header (a non-PHI, non-identifying header). Translation only changes *which language* the same generic text is returned in — it does not add exception detail, and a missing/malformed message key falls back to the historical English string rather than failing the response.

**Filter-level 401/403 — fixed.** All three filter-level auth-failure paths now return the `BaseResponseBody.Fail` envelope:

- **JWT token errors** (`expired`/`tampered`/`malformed`) — `JWTAuthFilter` routes parsing exceptions through `HandlerExceptionResolver` to `HealthCareExceptionHandler`'s `@ExceptionHandler(JwtException.class)` → `401` envelope.
- **Unauthenticated requests** (no credentials) — Spring Security's `ExceptionTranslationFilter` rejects these before MVC's exception resolver runs, so the handler-level `@ExceptionHandler(AuthenticationException.class)` never fires for them. `common/security/RestAuthenticationEntryPoint.java` now implements `AuthenticationEntryPoint` and writes the `401` envelope directly to the `HttpServletResponse`, using the same `MessageSource`-resolved, `Accept-Language`-aware message as the advice.
- **Authenticated-but-forbidden requests** — `common/security/RestAccessDeniedHandler.java` implements `AccessDeniedHandler` and writes the `403` envelope the same way.

Both are wired into `SecurityConfig` via `.exceptionHandling(exception -> exception.authenticationEntryPoint(...).accessDeniedHandler(...))`, and both log only the request path (no headers, bodies, or identifiers). Because the chain has no `httpBasic`/`formLogin`, unauthenticated access to a protected endpoint now yields the **401** envelope (Spring's default would have been a `403`). The handler-level `@ExceptionHandler(AuthenticationException.class)` / `@ExceptionHandler(AccessDeniedException.class)` methods are still useful and are left in place: they cover the rarer case where a `@PreAuthorize`-protected method throws directly and the request does reach MVC.

> **Open tension with `CLAUDE.md` §10:** §10 mandates `ProblemDetail` (RFC 7807) as the error envelope produced from the global handler. `BaseResponseBody.Fail` currently serves as both the success/fail wrapper and the error envelope, and carries no `timestamp`/`path` (the old `ErrorResponseDto` had both). Reconciling `ProblemDetail` vs. `Fail` is tracked as a follow-up in [2026-08-07_error-response-envelope.md](walkthroughs/2026-08-07_error-response-envelope.md).

## Known gaps (tracked, not yet addressed)

- No correlation-id propagation yet — `CorrelationIdFilter` was removed in commit `7f9cbe3`; the `correlationId` MDC placeholder is currently unpopulated.
- No role-based authorization rules exist yet (`anyRequest().authenticated()` only, no `@PreAuthorize`) — so the `403` path (`RestAccessDeniedHandler`) cannot be triggered by a real endpoint today; it is exercised by a direct unit-style test and will fire once `specialty`/`doctor`/`clinic` add role constraints.
