# Security

## Authentication (JWT)

`auth` now exists as a feature package (`features/auth/`): `AppUser` (`@Entity`, implements `UserDetails`), `UserRoles` (`PATIENT`, `DOCTOR`, `CLINIC_ADMIN`, `ADMIN`), and `AuthRepository`. The security plumbing lives in `common/security/`:

- **`JWTService`** — issues/parses HMAC-signed JWTs via `jjwt` (`io.jsonwebtoken`, added to `pom.xml`). `jwt.secret`, `jwt.token.expiry.time`, `jwt.refresh.token.expiry.time` are sourced from `${JWT_SECRET}` / `${JWT_TOKEN_EXPIRY_TIME}` / `${JWT_REFRESH_TOKEN_EXPIRY_TIME}` (`CLAUDE.md` §4 — no hardcoded secrets). Access tokens carry `id`/`name`/`email`/`roles` claims; refresh tokens carry `id` + a random `jti` (so two tokens minted in the same millisecond for the same user still hash to different values once persisted — see the refresh-token store below). `extractUserId`/`extractExpiration` are public (previously `extractUserId` was private) so `AuthServiceImpl` can resolve a presented refresh token's owner and expiry.

  **Bug fixed this pass:** all three `@Value` fields read `@Value("JWT_SECRET}")` (etc.) — missing the `${` prefix, so Spring injected the literal string `"JWT_SECRET}"` instead of resolving the placeholder. `getSecretKey()`'s `Decoders.BASE64.decode(jwtSecret)` would then fail on that literal string (not valid base64) the first time any code tried to generate or parse a token — meaning **no code path that actually used `JWTService` could ever have worked**. This had gone unnoticed because nothing called `JWTService.generateToken`/`generateRefreshToken` until this pass wired `AuthServiceImpl` up to it. Now `@Value("${JWT_SECRET}")` etc.
- **`AppAuthenticationProvider`** — verifies email + password (`BCryptPasswordEncoder`) against `AuthRepository` and returns an `Authentication` whose principal is the `AppUser` entity (not just the email), so downstream code can rely on a consistent principal type whether it came from a fresh login or a validated bearer token.
- **`JWTAuthFilter`** — a `OncePerRequestFilter` that extracts a `Bearer` token, validates it against the looked-up `AppUser`, and populates `SecurityContextHolder`. It is explicitly wired into the chain via `SecurityConfig`'s `.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)` — a bare `@Component` filter is **not** sufficient here, because Spring Boot would otherwise auto-register it as a generic servlet filter that runs *after* Spring Security's own `FilterChainProxy`, meaning a valid token would never reach `SecurityContextHolder` before the authorization check ran.
- **`SecurityConfig`** — `.anyRequest().authenticated()` for everything except `SecurityConstants.publicApis()`; stateless sessions; CSRF disabled (stateless bearer-token posture, `CLAUDE.md` §11).

`AppUser.roles` is mapped with `@ElementCollection` + `@CollectionTable(name = "user_roles")` (fetched `EAGER` — roles back `getAuthorities()`, which the filter chain reads outside any `@Transactional` boundary, so `LAZY` risks a `LazyInitializationException`).

**Now built:** `features/auth/controller/AuthController.java` exposes `login`/`refresh`/`logout`/`register/*` (see [03-api-reference.md](03-api-reference.md)); `AuthResponse` carries `accessToken`/`refreshToken`. See "Auth API — tokens, refresh, logout" below. No JWT-specific exception handling in `JWTAuthFilter`'s own path (see Known gaps below — an expired/malformed **access** token there still surfaces as a 500, not a 401; `AuthServiceImpl.refreshToken`/`logout` *do* handle a malformed/expired **refresh** token cleanly, see below); no JSON `AuthenticationEntryPoint` for filter-level 401s (see "Filter-level 401" below).

## Controller paths vs. `server.servlet.context-path`

`application.properties` sets `server.servlet.context-path=/api`, which the servlet container prefixes onto every request **before** Spring MVC matches it against a controller's `@RequestMapping`. Every controller in this project is mapped *without* repeating `/api` (`@RequestMapping("/v1/patients")`, not `@RequestMapping("/api/v1/patients")`) — the effective, client-facing path is `/api/v1/patients/...` once the container adds the context path back, matching `HomeController`'s pre-existing `/main/hello` (→ effective `/api/main/hello`) and `SecurityConstants.publicApis()`'s matching `/main/hello` entry.

**Bug fixed this pass:** `PatientProfileController`/`DoctorProfileController`/`AdminProfileController` (added in the previous pass) were mapped *with* the `/api` prefix (`@RequestMapping("/api/v1/patients")`), which would have doubled to an effective `/api/api/v1/patients/...` — unreachable at the documented path. Corrected to `/v1/patients` etc.; `docs/03-api-reference.md` was already documenting the *intended* effective path, so no doc change was needed there beyond a note explaining the convention. The new `AuthController` was built correctly from the start (`/v1/auth`).

## Method-level authorization (`@EnableMethodSecurity`)

`common/config/SecurityConfig.java` carries `@EnableMethodSecurity` (Spring Security 6) so `@PreAuthorize`/`@PostAuthorize` on controllers and services are actually enforced — previously nothing in the codebase enabled it, so any such annotation would have silently been a no-op. The three new profile controllers (below) each carry a class-level `@PreAuthorize("hasRole('...')")` matching their feature's role.

## Dependency Inversion: `AuthService` interface

`features/auth/service/AuthService.java` is now an interface (`login`, `registerPatient`, `registerDoctor`, `registerClinicAdmin`, `registerAdmin`); `AuthServiceImpl` is its sole implementation. This closes a Dependency Inversion violation — previously the only concrete class in the codebase, callers had nothing to depend on but the implementation itself. Every new feature service (`PatientProfileService`, `DoctorProfileService`, `AdminProfileService` — see below) follows the same interface + `*Impl` shape from the start (CLAUDE.md §6).

## Self-service profile controllers (patient / doctor / admin / clinic-admin)

`features/patient/controller/PatientProfileController.java`, `features/doctor/controller/DoctorProfileController.java`, `features/admin/controller/AdminProfileController.java`, and `features/admin/controller/ClinicAdminController.java` expose self-service endpoints gated by class-level `@PreAuthorize("hasRole('PATIENT'|'DOCTOR'|'ADMIN'|'CLINIC_ADMIN')")`. Each feature package organizes its controllers under `controller/` and services under `service/`.

- **Patient** exposes `GET`/`PATCH /api/v1/patients/me` and aggregate-scoped dependent management `POST`/`PATCH`/`DELETE /api/v1/patients/me/dependents/{id}`.
- **Doctor** exposes `GET`/`PATCH /api/v1/doctors/me`, aggregate-scoped credential management `POST`/`DELETE /api/v1/doctors/me/credentials`, and clinic affiliation review `GET /api/v1/doctors/me/affiliations` and `POST /api/v1/doctors/me/affiliations/{id}/respond`.
- **Platform Admin** exposes `GET`/`PATCH /api/v1/admins/me` and clinic creation `POST /api/v1/clinics`. `AdminProfileUpdateRequest` deliberately excludes `permissionsLevel` to prevent self-escalation.
- **Clinic Admin** exposes `GET`/`PATCH /api/v1/clinic-admins/me`, clinic profile modification `PATCH /api/v1/clinics/{id}` (authorized strictly against the caller's assigned `clinicId`), and doctor invitation/removal `POST /api/v1/clinic-admins/me/clinic/doctors/invite` and `DELETE /api/v1/clinic-admins/me/clinic/doctors/{doctorId}`.
- **Clinic** (`features/clinic/controller/ClinicController.java`) exposes public `GET /api/v1/clinics/{id}` and `GET /api/v1/clinics/{id}/doctors` alongside `POST /api/v1/clinics` (`ADMIN`) and `PATCH /api/v1/clinics/{id}` (`CLINIC_ADMIN`).
- **Specialty** (`features/specialty/controller/SpecialtyController.java`) exposes public `GET /api/v1/specialties` and `GET /api/v1/specialties/{id}` (localized via `Accept-Language`) alongside `POST /api/v1/specialties` (`ADMIN`) and `PATCH /api/v1/specialties/{id}` (`ADMIN`).

`common/exception/EntityNotFoundException.java` (new) is thrown by every profile/sub-resource lookup and mapped to `404` (`error.entityNotFound`) by `HealthCareExceptionHandler`.

## Auth API — tokens, refresh, logout

`features/auth/service/AuthServiceImpl.java` (`@Service`, `@RequiredArgsConstructor`, implements `AuthService`) is the auth business layer; `features/auth/controller/AuthController.java` exposes it (full endpoint table in [03-api-reference.md](03-api-reference.md)):

- **`login(LoginRequest)`** delegates the credential check to the existing `AuthenticationManager` (backed by `AppAuthenticationProvider`). Both failure modes — no such email and a wrong password — surface from the provider as the same `AuthenticationException`; `login` collapses them into a single `InvalidCredentialsException` (mapped to 401, `auth.invalidCredentials`) so a failed login never reveals which side failed.
- **`registerPatient` / `registerDoctor` / `registerClinicAdmin` / `registerAdmin`** (each `@Transactional`) build an `AppUser` carrying a single-element `roles` set, persist it, then persist the linked `@MapsId` profile (`PatientProfile` / `DoctorProfile` / `ClinicAdminProfile` / `AdminProfile`). Email/phone uniqueness is enforced by the `users.email` / `users.phone` DB unique constraints — a `DataIntegrityViolationException` from the save is rethrown as `EmailAlreadyRegisteredException` / `PhoneAlreadyRegisteredException` (409); there is no pre-save SELECT.
- **`registerClinicAdmin` / `registerAdmin` are not self-service** — `AuthController` gates them per-method with `@PreAuthorize("hasRole('ADMIN')")`; only an existing platform Admin can provision a ClinicAdmin/Admin.
- **Every success path mints tokens** — `login` and all four `register*` funnel through a shared `toAuthResponse(AppUser)` that calls `JWTService.generateToken`/`generateRefreshToken` and persists the refresh token's hash as a `RefreshToken` row (`persistRefreshToken`; see [02-database-schema.md](02-database-schema.md)).
- **`refreshToken(RefreshTokenRequest)` rotates**: validates the presented refresh token (JWT signature + expiry via `JWTService.isValid`, then a DB lookup by hash), rejects it if the stored row is missing or already `revoked` (**reuse detection** — a token that's already been rotated away, or logged out, can't be replayed), then flips that row to `revoked = true`, mints a **new** access+refresh pair, and persists the new refresh token's row. Both the JWT-parsing failure case (`JwtException` — malformed/expired/tampered) and the "not tracked/already revoked" case are translated to the same `InvalidCredentialsException` (401) used by `login`'s failure path — a client can't distinguish "your token was malformed" from "your token was already used," by the same never-reveal-which-check-failed principle.
- **`logout(RefreshTokenRequest)`** hashes the presented token and revokes the matching row if one exists — no JWT parsing needed (a logout doesn't need to prove the token is *still valid*, only identify *which* stored row to revoke). Idempotent: an unknown or already-revoked token is not an error.
- **Refresh-token storage** (`features/auth/enitity/RefreshToken.java`, `RefreshTokenRepository`) hashes the token with SHA-256 (not `BCryptPasswordEncoder`) before persisting — a refresh token is already a long, high-entropy string, so a fast, *deterministic* hash is both sufficient and necessary for an exact-match `findByTokenHash` lookup (BCrypt's random per-call salt makes it unsuitable for lookup, only for storage-then-compare). The raw token is never stored — a DB leak doesn't hand out valid bearer credentials directly (same rationale as password hashing). No revocation-store cleanup job exists yet (see [03-api-reference.md](03-api-reference.md) "Not built yet").

Passwords are hashed with the existing `BCryptPasswordEncoder` bean. Registration passwords must satisfy `@SecurePassword` (below); `LoginRequest.password` is deliberately exempt from the complexity/HIBP checks — a stored password may predate the policy — but is still capped at `@Size(max = 72)` (see below).

### `@SecurePassword` (password policy + HaveIBeenPwned)

`common/validation/SecurePassword.java` (+ `SecurePasswordValidator` in `common/validation/`) is a Bean-Validation constraint applied to every registration DTO's `password`:

1. **Max length** — `<= 72` characters, checked first. `BCryptPasswordEncoder` throws `IllegalArgumentException` for any raw password over 72 bytes at `encode()`/`matches()` time; without this check that would surface from `persistUser`/`login` as an unhandled 500 instead of a clean 400. Failure uses `{validation.password.tooLong}`. **Added this pass** — previously there was no upper bound at all. `LoginRequest.password` carries the same `@Size(max = 72)` cap directly (it doesn't use `@SecurePassword`, see above) — safe because every password that was ever successfully *stored* was already hashed by `.encode()`, which would itself have rejected anything over 72 bytes, so no legitimately-storable password is excluded.
2. **Complexity** — length ≥ 10 and at least one upper-case, one lower-case, one digit, and one non-alphanumeric character. Failure uses `{validation.password.weak}`.
3. **Compromise check** — delegates to the existing `CompromisedPasswordChecker` bean (`HaveIBeenPwnedRestApiPasswordChecker` from `SecurityConfig`), which calls the HIBP "Pwned Passwords" range API with only the first 5 hex chars of the password's SHA-1 (k-anonymity — the plaintext never leaves the server). A compromised password is rejected with `{validation.password.compromised}`.

If the HIBP lookup itself throws (network/timeout), behaviour is driven by `app.password.pwned-check.fail-open` (`common/config/PasswordPolicyProperties.java`): `true` (the default) logs a warning and **allows** the password so an outage does not block registration; `false` rejects it. Trade-off: the built-in client's HTTP timeout is not configurable from our code, so the "~2s" target is best-effort — reusing the existing bean avoids a second HIBP client (`CLAUDE.md` §17 reuse).

Domain exceptions live in `common/exception/` and are mapped by `HealthCareExceptionHandler`: `InvalidCredentialsException` → 401, `EmailAlreadyRegisteredException` / `PhoneAlreadyRegisteredException` → 409, `EntityNotFoundException` → 404, each with a localized message.

### Strict DTO validation (this pass)

Every request DTO across `auth`/`patient`/`doctor`/`admin` now carries explicit anti-abuse bounds beyond presence/format checks: `@Size` caps on every free-text field, `List<@NotBlank @Size(...)>` element constraints plus an outer `@Size(max = ...)` list-length cap on client-submitted lists (`allergies`, `specialties`, `credentials`), `@Digits(integer = 8, fraction = 2)` on `pricePerVisit`, `@Min(1900)` on a credential's `year`. `RegisterClinicAdminRequest.permissionsLevel` and `RegisterAdminRequest.department`/`permissionsLevel` gained explicit localized message keys (`{validation.permissionsLevel.required}`, `{validation.department.required}`) — previously bare `@NotBlank` with no message key, falling back to the generic (unlocalized-in-intent) Bean Validation default. New Jakarta constraint types introduced by this pass (`NotEmpty`, `Positive`, `Min`, `Digits`) each got a bundle override added to both `messages.properties`/`messages_ar.properties`, per the project's own documented convention ([05-localization.md](05-localization.md)) of adding a constraint's key "as features start using them."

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

**Filter-level 401 — currently unfixed.** Spring Security's `ExceptionTranslationFilter` rejects unauthenticated requests before they reach MVC's exception resolver, so the `@ExceptionHandler(AuthenticationException.class)` method in `HealthCareExceptionHandler` does **not** fire for those rejections — today that means Spring's default empty-body 401 (`WWW-Authenticate: Basic realm="Realm"`), not the project's `BaseResponseBody.Fail` envelope. A `common/security/RestAuthenticationEntryPoint.java` implementing `AuthenticationEntryPoint`, wired into `SecurityConfig` via `.exceptionHandling(ex -> ex.authenticationEntryPoint(...))`, would close this gap by writing the envelope directly to the `HttpServletResponse` — **this class does not exist yet**; an earlier walkthrough ([2026-08-08_rest-401-entry-point.md](walkthroughs/2026-08-08_rest-401-entry-point.md)) documented it as built, but the file was never committed and the `SecurityConfig` that landed instead is the JWT-auth version described above. The handler-level `@ExceptionHandler(AuthenticationException.class)` is still useful and is left in place: it covers the rarer case where a `@PreAuthorize`-protected method throws an `AuthenticationException` directly and the request does reach MVC. The 403 case (`AccessDeniedException`) has the same filter-bypass issue and is likewise **not** routed through a custom `AccessDeniedHandler`.

> **Open tension with `CLAUDE.md` §10:** §10 mandates `ProblemDetail` (RFC 7807) as the error envelope produced from the global handler. `BaseResponseBody.Fail` currently serves as both the success/fail wrapper and the error envelope, and carries no `timestamp`/`path` (the old `ErrorResponseDto` had both). Reconciling `ProblemDetail` vs. `Fail` is tracked as a follow-up in [2026-08-07_error-response-envelope.md](walkthroughs/2026-08-07_error-response-envelope.md).

## Known gaps (tracked, not yet addressed)

- `AuthController` now exists (`login`/`refresh`/`logout`/`register/*`) and issues real tokens, so the patient/doctor/admin profile controllers are reachable end-to-end with a real `Bearer` token for the first time this pass.
- No `RestAuthenticationEntryPoint` / `AccessDeniedHandler` — filter-level 401s and 403s still use Spring's default (empty body, no JSON envelope) instead of `BaseResponseBody.Fail`. See "Filter-level 401" above.
- **Partial JWT exception handling**: `AuthServiceImpl.refreshToken`/`logout` now catch `JwtException` from parsing a presented *refresh* token and translate it to `InvalidCredentialsException` (401) — see "Auth API" above. `JWTAuthFilter`'s own *access*-token validation path is unchanged: it routes any exception from token parsing through `HandlerExceptionResolver`, which falls through to the generic `@ExceptionHandler(Exception.class)` — **an expired or tampered access token still returns `500`, not `401`, on every non-auth endpoint.** `HealthCareExceptionHandler` still has no dedicated handler for `ExpiredJwtException`/`JwtException`/`SignatureException`.
- No refresh-token cleanup — `refresh_tokens` rows (expired or revoked) are never purged; no scheduled job exists.
- No "revoke all sessions" — `/logout` only revokes the one presented refresh token, not every token issued to that user.
- No real `createdBy`/`updatedBy` actor attribution yet — `AuditorAwareImpl` returns the fixed `"System User"` until it reads `SecurityContextHolder`, which is now populated by `JWTAuthFilter` for authenticated requests — wiring `AuditorAwareImpl` to it is the remaining step.
- No correlation-id propagation yet — `CorrelationIdFilter` was removed in commit `7f9cbe3`; the `correlationId` MDC placeholder is currently unpopulated.
