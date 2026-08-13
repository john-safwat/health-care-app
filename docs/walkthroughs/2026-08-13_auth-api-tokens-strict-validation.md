# 2026-08-13 — Auth API (login/token/refresh/logout, all 4 roles) + strict DTO validation

## Summary

Built the first HTTP entry point for authentication (`AuthController`: login, refresh, logout, and all four `register/*` endpoints) and wired real JWT access + refresh token issuance into `AuthServiceImpl`, backed by a new server-side refresh-token revocation store (`RefreshToken` entity, created via Hibernate `ddl-auto` like every other table — no Flyway migration). `/refresh` rotates the presented refresh token and detects reuse of an already-rotated token; `/logout` revokes a token outright. Along the way, closed two pre-existing bugs that would have blocked this from ever working: `JWTService`'s `@Value` placeholders were missing their `${` prefix (so no token could ever have been generated), and `SecurePasswordValidator` had no upper bound on password length (a password over BCrypt's 72-byte hash-time limit would have crashed registration with an unhandled 500). Also discovered and fixed that the three existing role-profile controllers (`Patient`/`Doctor`/`AdminProfileController`, from the previous pass) were mapped with a redundant `/api` prefix that would have doubled with `server.servlet.context-path=/api`, making them unreachable at their documented path.

Separately, added `@Size`/list-length/`@Digits`/`@Min` strict-validation bounds across every request DTO in `auth`/`patient`/`doctor`/`admin`, and localized message keys for two fields (`RegisterClinicAdminRequest.permissionsLevel`, `RegisterAdminRequest.department`) that previously had bare `@NotBlank` with no message key.

## Files changed

### Bug fixes
- `common/security/JWTService.java` — `@Value("JWT_SECRET}")` → `@Value("${JWT_SECRET}")` (and the two expiry fields); `extractUserId` widened `private` → `public`; new public `extractExpiration(String)`; `generateRefreshToken` now includes a random `jti` claim (so two tokens minted in the same millisecond for the same user still hash to different values once persisted).
- `common/validation/SecurePasswordValidator.java` — new max-length check (`<= 72`, checked before complexity), new `{validation.password.tooLong}` message.
- `features/patient/controller/PatientProfileController.java`, `features/doctor/controller/DoctorProfileController.java`, `features/admin/controller/AdminProfileController.java` — `@RequestMapping("/api/v1/...")` → `@RequestMapping("/v1/...")` (context-path double-prefix fix; effective client-facing path is unchanged, only the internal mapping value).

### New: refresh-token revocation store
- `features/auth/enitity/RefreshToken.java` — `@Entity`, `@ManyToOne` to `AppUser` (unidirectional), `tokenHash` (SHA-256+Base64, unique), `expiresAt`, `revoked`, `createdAt`.
- `features/auth/repository/RefreshTokenRepository.java` — `findByTokenHash`.

### New: Auth API
- `features/auth/dto/RefreshTokenRequest.java` — `{refreshToken}`, used by both `/refresh` and `/logout`.
- `features/auth/controller/AuthController.java` — `POST /v1/auth/{login,refresh,logout,register/patient,register/doctor,register/clinic-admin,register/admin}` (effective `/api/v1/auth/...`); the two `register/clinic-admin`/`register/admin` methods carry `@PreAuthorize("hasRole('ADMIN')")`, everything else is public.
- `common/security/SecurityConstants.java` — `publicApis()` gains `/v1/auth/{login,refresh,logout,register/patient,register/doctor}`.

### Service layer
- `features/auth/dto/AuthResponse.java` — gains `accessToken`/`refreshToken` (removes the old TODO comment).
- `features/auth/service/AuthService.java` (interface) — gains `refreshToken(RefreshTokenRequest)`, `logout(RefreshTokenRequest)`.
- `features/auth/service/AuthServiceImpl.java` — injects `JWTService` + `RefreshTokenRepository`; `toAuthResponse` now mints + persists a token pair; new `refreshToken`/`logout`/`persistRefreshToken`/`hashToken` methods. A malformed/expired/tampered refresh token (`JwtException`) or an unparsceable "id" claim (`IllegalArgumentException`) is caught and translated to the existing `InvalidCredentialsException` (401) — never leaks as a raw JWT exception (500).

### Strict validation
- `features/auth/dto/LoginRequest.java` — `@Size(max = 72)` on `password`, `@Size(max = 255)` on `email`.
- `features/auth/dto/RegisterPatientRequest.java`, `RegisterDoctorRequest.java` (+ `CredentialInput`), `RegisterClinicAdminRequest.java`, `RegisterAdminRequest.java` — `@Size` on every free-text field, `List<@NotBlank @Size(...)>` + outer list-length cap on `allergies`/`specialties`/`credentials`, `@Digits(integer = 8, fraction = 2)` on `pricePerVisit`, `@Min(1900)` on credential `year`; `RegisterClinicAdminRequest.permissionsLevel` and `RegisterAdminRequest.department`/`permissionsLevel` gained `{validation.permissionsLevel.required}`/`{validation.department.required}` message keys (previously bare `@NotBlank`, no key).
- `features/patient/dto/PatientProfileUpdateRequest.java`, `DependentRequest.java`, `InsuranceRequest.java`; `features/doctor/dto/DoctorProfileUpdateRequest.java`, `CredentialRequest.java`; `features/admin/dto/AdminProfileUpdateRequest.java` — same category of `@Size`/list-length bounds. Nullability/requiredness on already-optional PATCH fields was **not** changed (that's existing PATCH-merge semantics, out of scope here).
- `common/i18n/MessageKeys.java` + `messages.properties` + `messages_ar.properties` — new keys (`validation.password.tooLong`, `validation.department.required`, `validation.permissionsLevel.required`, `validation.refreshToken.required`) plus bundle overrides for constraint types newly introduced by this pass (`NotEmpty`, `Positive`, `Min`, `Digits`), per the project's own documented convention in [05-localization.md](../05-localization.md).

### Tests
- `src/test/java/.../auth/service/AuthServiceTest.java` — `@Mock JWTService`/`RefreshTokenRepository` added; shared `@BeforeEach` `lenient()`-stubs token issuance so the 9 pre-existing tests still pass without individually stubbing it; `login_success` now also asserts `accessToken`/`refreshToken`; 7 new tests covering `refreshToken` (success/rotation, malformed token, unknown user, untracked token, reuse-of-revoked-token) and `logout` (revokes matching token, idempotent for unknown token). 16 tests total (was 9).
- `src/test/java/.../common/validation/SecurePasswordValidatorTest.java` — new test for the max-length rejection.

## API changes

7 new endpoints under `/api/v1/auth`: `POST {login, refresh, logout, register/patient, register/doctor, register/clinic-admin, register/admin}`. Full reference in [03-api-reference.md](../03-api-reference.md) (new **Auth** section). `AuthResponse` gained `accessToken`/`refreshToken` fields — a breaking-in-shape change to a DTO that had no controller exposing it before this pass, so no prior client contract broke.

## Schema changes

New table `refresh_tokens` (see [02-database-schema.md](../02-database-schema.md)) — created via Hibernate `ddl-auto`, same mechanism as every other table in this project (no Flyway migration exists yet). Additive only.

## Security impact

- **Two blocking bugs fixed**: `JWTService`'s broken `@Value` placeholders (no token could ever have been generated before this pass touched the code path) and `SecurePasswordValidator`'s missing max-length check (would have 500'd on an oversized password).
- **One routing bug fixed**: the three role-profile controllers' redundant `/api` prefix, which would have made them unreachable at their documented path once anything actually tried to call them (nothing had, until this pass built the login flow that issues tokens to call them with).
- New refresh-token rotation + reuse detection: a stolen-then-replayed refresh token is rejected once the legitimate holder has rotated past it.
- `register/clinic-admin`/`register/admin` are gated `@PreAuthorize("hasRole('ADMIN')")` — the first time either has ever been reachable via HTTP at all.
- Strict DTO validation closes several "unbounded input" gaps (list length, string length) that existed since the DTOs were first written.

## Configuration

None — no new `application.yml`/`application.properties` keys, no new environment variables. (`JWT_SECRET`/`JWT_TOKEN_EXPIRY_TIME`/`JWT_REFRESH_TOKEN_EXPIRY_TIME` already existed as required env vars; they just weren't being read correctly until this pass's bug fix.)

## Known limitations or follow-up tasks

- No refresh-token cleanup job — `refresh_tokens` rows accumulate indefinitely.
- No "revoke all sessions" — `/logout` only revokes the one presented token.
- `JWTAuthFilter`'s own access-token parsing still has no JWT-specific exception handling (an expired/tampered **access** token still 500s) — only the new refresh-token path (`AuthServiceImpl`) handles this cleanly. Tracked in [04-security.md](../04-security.md) Known gaps.
- No Flyway — `refresh_tokens` was added via `ddl-auto`, consistent with every other table; introducing Flyway now would require a baseline migration reproducing the entire existing schema, a much larger and separate undertaking.
- No first-admin bootstrapping story — `register/clinic-admin`/`register/admin` require an existing `ADMIN`, but there's no seed/bootstrap mechanism to create the very first one.
