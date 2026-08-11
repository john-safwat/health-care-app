# 2026-08-11 — `auth` feature moved out of `features/`; package layout aligned with `CLAUDE.md` §1

## Summary

The `auth` feature — `AppUser`, `UserRoles`, `AuthRepository` — still lived under the legacy `features/auth/` tree (with a misspelled `enitity` sub-package) left over from before the codebase was aligned to `CLAUDE.md` §1's feature-first layout. This change moves the entities into `com.elevate.health_care.auth` directly, the repository into `com.elevate.health_care.auth.repository`, updates every `package`/`import` (including the three `common/security/` classes that reference them), deletes the now-empty `features/` tree, and fixes a JWT `@Value` regression introduced by commit `a3f4ae9`. The prior walkthrough's "package layout deviates from `CLAUDE.md` §1" known-limitation is now closed.

## Files changed

### `src/main/java/com/elevate/health_care/auth/` (new package)

- **`AppUser.java`** — moved from `features/auth/enitity/`; `package` changed from `features.auth.enitity` to `com.elevate.health_care.auth`. Entity content unchanged.
- **`UserRoles.java`** — moved from `features/auth/enitity/`; `package` updated to `com.elevate.health_care.auth`. Enum content unchanged.
- **`repository/AuthRepository.java`** — moved from `features/auth/repository/`; `package` updated to `com.elevate.health_care.auth.repository`; import updated to `com.elevate.health_care.auth.AppUser`.

### `src/main/java/com/elevate/health_care/common/security/`

- **`JWTService.java`** — import updated to `com.elevate.health_care.auth.AppUser`. (The `@Value` fix is covered by commit 2 of this change — see below.)
- **`JWTAuthFilter.java`** — import updated to `com.elevate.health_care.auth.repository.AuthRepository`.
- **`AppAuthenticationProvider.java`** — import updated to `com.elevate.health_care.auth.repository.AuthRepository`.

### `src/main/java/com/elevate/health_care/`

- **`HomeController.java`** — removed the commented-out `@PostAuthorize("permitAll()")` line and its now-unused import (`CLAUDE.md` §17 — no commented-out code).
- **`features/`** — entire tree deleted after the moves.

### `src/main/resources/`

- **`application.properties`** — fixed a stale comment referencing `SupportedLocales.kt` (now `SupportedLocales.java`).

### `docs/`

- **`01-project-overview.md`** — `features/auth/` → `auth/`, with a pointer to this walkthrough.
- **`04-security.md`** — `features/auth/` → `auth/`.
- **`walkthroughs/2026-08-08_jwt-auth-wiring.md`** — added a correction note: the "package layout deviates" limitation it listed is resolved by this refactor.
- **`walkthroughs/README.md`** — new index entry for this walkthrough.

## API changes

None — no endpoints were added, removed, or altered (`docs/03-api-reference.md` still does not exist).

## Schema changes

None.

## Security impact

None — the refactor is package-only and behavior-preserving; no roles, endpoints, or authorization rules changed.

## Configuration

None.

## Known limitations / follow-up tasks

- **`JWTService` `@Value` regression fixed in the second commit of this change.** Commit `a3f4ae9` had changed the three annotations from `${jwt.secret}` / `${jwt.token.expiry.time}` / `${jwt.refresh.token.expiry.time}` to bare `JWT_SECRET}` / `JWT_TOKEN_EXPIRY_TIME}` / `JWT_REFRESH_TOKEN_EXPIRY_TIME}` (missing `${`), which would have bound literal strings — breaking token signing (invalid Base64 secret) and expiry parsing at runtime. Restored to the property keys defined in `application-{dev,prod}.properties` (`jwt.secret=${JWT_SECRET}`, etc.). Split into its own commit because it is a behavior fix distinct from the package refactor.
- The `common/respose/` package-name typo (documented in `01-project-overview.md`) remains untouched.
