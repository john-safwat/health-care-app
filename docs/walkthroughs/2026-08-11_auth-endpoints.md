# 2026-08-11 — `auth` endpoints land (signup / login / refresh) + first integration tests

## Summary

Built the `auth` feature's HTTP surface: `POST /v1/auth/signup`, `POST /v1/auth/login`, `POST /v1/auth/refresh`, backed by a new `AuthController` → `AuthService`/`AuthServiceImpl` → `AuthRepository` chain (with `AuthMapper` and `dto/` records), wrapped in the `BaseResponseBody` envelope. Self-signup is deliberately `PATIENT`-only (no `role` field — prevents privilege escalation; `DOCTOR`/`CLINIC_ADMIN`/`ADMIN` provisioning is deferred to an admin flow). Emails are normalized to lowercase on signup and login lookup so authentication is case-insensitive. Added the project's **first real automated tests** (Testcontainers Postgres + MockMvc integration tests) per the approved plan.

The runtime smoke test surfaced a **second reserved-word `user` bug**: Flyway created the table correctly, but Hibernate generated queries as `from user` (unquoted), and Postgres resolves the unquoted `user` token to the keyword, not the table — so `findByEmail` and signup inserts failed with `column au1_0.id does not exist` even though `ddl-auto=validate` passed. Fixed by mapping `@Table(name = "\"user\"")` on `AppUser` so Hibernate quotes the table name in SQL. (See the correction note in the [Flyway bootstrap walkthrough](2026-08-11_flyway-bootstrap.md).)

Also closed two tracked security gaps: `@ExceptionHandler(JwtException.class)` → `401` (expired/tampered/malformed tokens no longer surface as `500`), and `AuditorAwareImpl` now reads the authenticated principal from `SecurityContextHolder` (`createdBy`/`updatedBy` attribution, falling back to `"System User"` for unauthenticated writes like signup).

## Files changed

### `src/main/java/com/elevate/health_care/auth/`

- **`AuthController.java`** *(new)* — `@RestController` at `/v1/auth`, three `POST` endpoints, springdoc `@Operation`/`@ApiResponse` annotations, `BaseResponseBody.success(...)` envelope with localized success messages.
- **`AuthService.java`** *(new)* — interface: `signup`, `login`, `refresh`.
- **`AuthServiceImpl.java`** *(new)* — signup (email/phone uniqueness → `DuplicateResourceException`, BCrypt encode, always `PATIENT`, `saveAndFlush` with a `DataIntegrityViolationException` fallback for race conditions); login (`AuthenticationManager` → `AppAuthenticationProvider`); refresh (`jwtService.extractUserId` → reload user → `jwtService.isValid` → fresh token pair; `JwtException`/bad id → `BadCredentialsException` → `401`).
- **`mapper/AuthMapper.java`** *(new)* — `AppUser` + token pair → `AuthResponse`.
- **`dto/SignupRequest.java`**, **`dto/LoginRequest.java`**, **`dto/RefreshTokenRequest.java`**, **`dto/AuthUserResponse.java`**, **`dto/AuthResponse.java`** *(new)* — request/response records with Jakarta Bean Validation on the request DTOs.
- **`AppUser.java`** — `@Table(name = "\"user\"")` (reserved-word quoting fix).
- **`repository/AuthRepository.java`** — added `findByPhone`.

### `src/main/java/com/elevate/health_care/common/`

- **`exception/DuplicateResourceException.java`** *(new)* — runtime exception carrying a message-bundle key + English default, mapped to `409`.
- **`exception_handler/HealthCareExceptionHandler.java`** — added `@ExceptionHandler(DuplicateResourceException)` → `409 CONFLICT` and `@ExceptionHandler(JwtException)` → `401` (closes the "bad token → 500" gap).
- **`security/SecurityConstants.java`** — public paths now include `/v1/auth/signup`, `/v1/auth/login`, `/v1/auth/refresh`.
- **`security/JWTService.java`** — `extractUserId` made public (refresh flow); added `accessTokenExpiryMillis()`.
- **`security/AppAuthenticationProvider.java`** — login lookup lowercases the email (matches signup normalization).
- **`audit/AuditorAwareImpl.java`** — reads the authenticated principal via Spring Security's `UserDetails` contract (login identifier = email) from `SecurityContextHolder`, else `"System User"`.
- **`i18n/MessageKeys.java`** — new keys for auth success messages and duplicate/invalid-token errors.

### `src/main/resources/`

- **`i18n/messages.properties`**, **`i18n/messages_en.properties`**, **`i18n/messages_ar.properties`** — new keys in all three bundles (incl. Arabic): `auth.signup.success`, `auth.login.success`, `auth.refresh.success`, `error.emailAlreadyRegistered`, `error.phoneAlreadyRegistered`, `error.accountAlreadyExists`, `error.invalidRefreshToken`.

### `src/test/java/com/elevate/health_care/auth/`

- **`AuthFlowIntegrationTest.java`** *(new)* — `@SpringBootTest` + `@AutoConfigureMockMvc` + Testcontainers `PostgreSQLContainer` (via `@ServiceConnection`, so the Flyway migrations and JPA mapping run against a real Postgres). Six tests: signup `201` (tokens + `PATIENT` role), duplicate email `409`, login `200`, wrong password `401`, refresh `200`, garbage refresh token `401`. A throwaway JWT signing key and `spring.docker.compose.enabled=false` are injected via `@SpringBootTest` properties (test-only key; the real key comes from the `JWT_SECRET` env var per `CLAUDE.md` §4).

### `pom.xml`

- Added test-scope `spring-boot-testcontainers`, `org.testcontainers:postgresql`, `org.testcontainers:junit-jupiter` (explicit `1.20.4` — Boot 4.1 does **not** manage Testcontainers versions).

### `docs/`

- **`03-api-reference.md`** *(new)* — endpoint reference (envelope, auth endpoints, token payloads, `PATIENT`-only signup).
- **`04-security.md`** — auth endpoints documented; `JwtException → 401` and `AuditorAwareImpl` updates; known-gaps list pruned (AuthController/JWT-handling/auditor gaps closed; filter-level 401 entry point still open, now with a 403 nuance noted).
- **`01-project-overview.md`** — `auth/` feature now described with its controller/service/dto; `common/exception/` now lists `DuplicateResourceException`; auditing section updated.
- **`README.md`** — `03-api-reference.md` now linked instead of "created on first endpoint work".
- **`walkthroughs/README.md`** — new index entry.
- **`2026-08-11_flyway-bootstrap.md`** — correction note on the reserved-word `"user"` story + auditor bullet now resolved.

## API changes

- `POST /v1/auth/signup` (public, `201`, always creates `PATIENT`) — new.
- `POST /v1/auth/login` (public, `200`) — new.
- `POST /v1/auth/refresh` (public, `200`) — new.
- `docs/03-api-reference.md` created (first endpoint work) and updated for the above.

## Schema changes

None — no new migration. (The `"user"` table shape from `V1` is unchanged; the quoting fix is entity-level only.)

## Security impact

- Signup is `PATIENT`-only; no self-assigned roles.
- Emails normalized to lowercase (case-insensitive auth) — a case-variant duplicate can no longer register.
- `@ExceptionHandler(JwtException.class)` → `401` envelope for expired/tampered/malformed tokens (previously `500`).
- `createdBy`/`updatedBy` now attribute writes to the authenticated actor's login identifier, `"System User"` fallback for signup.
- New error messages (`emailAlreadyRegistered`, `phoneAlreadyRegistered`, `invalidRefreshToken`) — no PHI in messages.

## Configuration

- No new environment variables. Test resources inject a throwaway `jwt.secret` + expiry values via `@SpringBootTest` properties (tests must run with Docker for Testcontainers).

## Known limitations / follow-up tasks

- No `logout` (token revocation), reset-password, or MFA — stateless JWT means logout is client-side token discard until a revocation store exists.
- Email uniqueness relies on lowercase normalization + a case-sensitive unique constraint; a case-insensitive unique index (`citext` or `lower(email)`) is a candidate `V2` migration if case-variant duplicates become a real concern.
- `DOCTOR` / `CLINIC_ADMIN` / `ADMIN` provisioning flow not built (self-signup is `PATIENT` only by design).
- Filter-level 401/403 envelope (`RestAuthenticationEntryPoint` / `AccessDeniedHandler`) still not built — tracked in `04-security.md`.
- **Automated tests are DB-dependent:** both integration test classes require Docker (Testcontainers Postgres). `HealthCareApplicationTests` also uses Testcontainers (see the correction note in the [Flyway bootstrap walkthrough](2026-08-11_flyway-bootstrap.md)), so `mvnw verify` is self-contained — no `DATABASE_URL` / `DATABASE_USERNAME` / `DATABASE_PASSWORD` env vars needed, and no Docker Compose instance is started. Previously this test booted against the dev datasource (compose or `DATABASE_URL`), which made `clean verify` depend on the local machine (e.g. this machine's port 5433 held by an unrelated `asset-db` container forced a throwaway Postgres on 55433 with `SPRING_DOCKER_COMPOSE_ENABLED=false`).
