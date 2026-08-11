# 2026-08-11 — Auth security & correctness bugfixes

## Summary

A full review of the `auth` feature surfaced five real problems, all fixed in this change:

1. **Blank phone → false 409.** `SignupRequest.phone` with an empty/whitespace value was persisted as `""` (not `null`), so a second signup without a phone collided with the `phone` UNIQUE column and returned a misleading `409 "account already exists"`. Now covered by two integration tests (see `test/` below).
2. **Access tokens were interchangeable with refresh tokens.** The refresh endpoint accepted any valid, non-expired token whose `id` matched a user — a leaked access token could be rotated for a fresh pair forever. Tokens now carry a `type` claim (`access`/`refresh`) and `POST /v1/auth/refresh` rejects anything that is not `type=refresh`.
3. **Signed-but-malformed `id` claim → 500.** `UUID.fromString(userId)` ran outside the `try` in the refresh flow, so a token signed with our secret but carrying a non-UUID `id` escaped as `IllegalArgumentException` → generic `500` instead of `401`.
4. **`getAuthorities()` had no `ROLE_` prefix.** The first future `@PreAuthorize("hasRole('DOCTOR')")` would silently never match, because Spring's `hasRole()` looks for `ROLE_DOCTOR`.
5. **Unused `CompromisedPasswordChecker` bean.** `HaveIBeenPwnedRestApiPasswordChecker` was registered but never injected anywhere — dead code that, if it ever ran, would make an external HTTP call on every login.

Plus config/hygiene items: SQL + bound-parameter logging (`org.hibernate.SQL=DEBUG`, `jdbc.bind=TRACE`) was in the **base** `application.properties` (i.e. also prod) and has moved to the `dev` profile only; dead logging properties (`logging.file.name`, `logging.pattern.*`, `logging.logback.rollingpolicy.*`) that the custom `logback-spring.xml` ignores were removed; and the leftover Arabic-bundle string `home.hello=testing hello message` was replaced with a real Arabic translation.

## Files changed

### `auth/`

- `AuthServiceImpl.java` — blank phone normalized to `null`; refresh now requires `type=refresh`, parses the user `id` inside the guarded `try` (→ 401), and issues `BadCredentialsException` for every bad-token path.
- `AppUser.java` — `getAuthorities()` returns `ROLE_`-prefixed authorities (`ROLE_PATIENT`, …).

### `common/`

- `security/JWTService.java` — tokens carry a `type` claim (`access`/`refresh`); new `isRefreshToken(token)`.
- `config/SecurityConfig.java` — removed the unused `CompromisedPasswordChecker`/`HaveIBeenPwnedRestApiPasswordChecker` bean.

### `resources/`

- `application.properties` — removed `logging.level.org.hibernate.*`, `logging.file.name`, `logging.pattern.*`, `logging.logback.rollingpolicy.*` (SQL logging is dev-only; the rest were dead).
- `application-dev.properties` — added the dev-only SQL `DEBUG`/`TRACE` logging lines.
- `i18n/messages_ar.properties` — `home.hello` is now `مرحبًا بالعالم`.

### `test/`

- `auth/AuthFlowIntegrationTest.java` — added `signup_twoBlankPhones_bothSucceed` (two signups without a phone both return `201`, no false `409`) and `signup_blankPhone_doesNotConflictWithRealPhone` (a blank phone doesn't collide with an existing real phone).

### `docs/`

- `03-api-reference.md` — token payloads now document the `type` claim and refresh's `type=refresh` enforcement.
- `04-security.md` — JWT payloads + `type` enforcement; `getAuthorities()` now documented as `ROLE_`-prefixed so `hasRole(...)` works.
- `01-project-overview.md` — Arabic documented as the default locale.
- `05-localization.md` — default locale corrected to Arabic (`ar`); domain-translation example uses `name_ar` as the NOT NULL default-locale column.
- `walkthroughs/README.md` — index entry for this file.

## API changes

No endpoint paths changed. Behavioural changes:

- `POST /v1/auth/signup` — `"phone": ""` / whitespace-only is now treated as "no phone" (stored `null`); previously it created a distinct value that collided with later no-phone signups.
- `POST /v1/auth/refresh` — now rejects `type=access` tokens with `401` (previously accepted them); a signed-but-malformed `id` claim now returns `401` instead of `500`.
- Token payloads — every token now carries a `type` claim (`access` or `refresh`).

`docs/03-api-reference.md` updated.

## Schema changes

None — no new migration. (The `phone` column and its UNIQUE constraint are unchanged; the fix is normalization at the service layer.)

## Security impact

- **Token-type separation** closes the access-token-as-refresh-token replay path (`security`).
- **`ROLE_`-prefixed authorities** make future `@PreAuthorize("hasRole(...)")` rules actually match (`security`).
- **SQL/bind-parameter logging removed from prod** — `jdbc.bind=TRACE` would have printed emails/phones/names in WHERE clauses into prod logs, violating the no-PHI-in-logs rule (`security`, `logging`).
- Removed a bean that would have introduced an external network call (`HaveIBeenPwned`) into the auth path if it had ever been wired (`security`).

## Configuration

- `application.properties`: removed `logging.level.org.hibernate.SQL`, `logging.level.org.hibernate.orm.jdbc.bind`, `logging.file.name`, `logging.pattern.console`, `logging.pattern.file`, `logging.logback.rollingpolicy.max-file-size`, `logging.logback.rollingpolicy.max-history`.
- `application-dev.properties`: added the two `logging.level.org.hibernate.*` lines (dev only).
- No new environment variables.

## Known limitations / follow-up tasks

- Refresh rotation is still fully stateless — a stolen refresh token remains valid until expiry (revocation requires a token store, still deferred).
- `AppUser` still lacks the id-based `equals`/`hashCode` and explicit protected no-arg of `CLAUDE.md` §5.2 — harmless today (roles collection is the only association and is `EAGER`), tracked as a follow-up.
- `JWTService` still reads its settings via `@Value` rather than a typed `@ConfigurationProperties` (`CLAUDE.md` §14) — refactor deferred, no behavioural impact.
