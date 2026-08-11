# 2026-08-08 — JWT authentication lands (`auth` feature + `common/security/`)

## Summary

The first feature package, `features/auth/` (`AppUser`, `UserRoles`, `AuthRepository`), and a full stateless-JWT authentication stack in `common/security/` (`JWTService`, `JWTAuthFilter`, `AppAuthenticationProvider`, `SecurityConstants`) plus `common/config/SecurityConfig.java` were already staged uncommitted in the working tree. Before committing, the auth/JWT logic was reviewed end-to-end per a user request; the review found three boot/auth-breaking bugs and two correctness bugs, all fixed here. `docs/04-security.md` and one prior walkthrough were also corrected — they described a `RestAuthenticationEntryPoint` that was never actually committed.

## Files changed

### `src/main/java/com/elevate/health_care/features/auth/` (new package)

- **`enitity/AppUser.java`** *(new)* — `@Entity implements UserDetails`. Bug fixes applied:
  - `roles` (`Set<UserRoles>`) was annotated with only `@Enumerated(EnumType.STRING)` + `@Column` — JPA requires `@ElementCollection` for a collection of basic/enum values; as written, Hibernate would fail to build the `SessionFactory` at boot. Fixed with `@ElementCollection(fetch = FetchType.EAGER)` + `@CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))`. `EAGER` is a deliberate deviation from `CLAUDE.md` §5.2's LAZY-by-default guidance: roles back `getAuthorities()`, which `JWTAuthFilter` reads outside any `@Transactional` boundary, so `LAZY` risks a `LazyInitializationException` there.
  - `getUsername()` was hardcoded to return `""`. Fixed to return `email` — the field the app actually authenticates by, and the value that was silently going into the JWT `"name"` claim as an empty string via `JWTService.generateToken()`.
- **`enitity/UserRoles.java`** *(new)* — enum: `PATIENT`, `DOCTOR`, `CLINIC_ADMIN`, `ADMIN`. Unchanged.
- **`repository/AuthRepository.java`** *(new)* — `JpaRepository<AppUser, UUID>` + `findByEmail`. Unchanged.

### `src/main/java/com/elevate/health_care/common/security/` (new package)

- **`JWTService.java`** *(new)* — issues/parses HMAC-signed JWTs (`jjwt`). `generateToken` embeds `id`/`name`/`email`/`roles`; `generateRefreshToken` embeds only `id`. `isValid` checks the token's `id` claim against the looked-up user and expiry. Reviewed, no changes needed.
- **`AppAuthenticationProvider.java`** — bug fixes applied:
  - `passwordEncoder` and `repository` were declared without `final`. `@RequiredArgsConstructor` only wires `final` fields, so both were silently left `null` by Spring — every call to `authenticate()` would `NullPointerException`. Fixed by making both `final`.
  - `authenticate()` returned `new UsernamePasswordAuthenticationToken(email, password, roles)` on success — principal was the raw `email` string (inconsistent with `JWTAuthFilter`, which uses the `AppUser` entity as principal) and the plaintext password lingered in the token's credentials. Fixed to return `new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities())`, matching `JWTAuthFilter`'s convention so any code reading `@AuthenticationPrincipal AppUser` gets a consistent type regardless of whether the request was authenticated via login or via bearer token.
- **`JWTAuthFilter.java`** — `OncePerRequestFilter`: extracts `Bearer` token, resolves the user, validates, populates `SecurityContextHolder`; `shouldNotFilter` skips `SecurityConstants.publicApis()`. Reviewed, no code changes needed — but see `SecurityConfig.java` below, since the filter was inert without being wired into the chain.
- **`SecurityConstants.java`** — removed a duplicate `"/api-docs"` entry in the `publicApis()` array (cosmetic).

### `src/main/java/com/elevate/health_care/common/config/`

- **`SecurityConfig.java`** *(new)* — bug fix applied:
  - `JWTAuthFilter` was never added to `HttpSecurity` via `addFilterBefore`. Because it's only a bare `@Component`, Spring Boot auto-registers `OncePerRequestFilter` beans as generic servlet filters with default (very late) order — well *after* Spring Security's own `FilterChainProxy`, which Spring Boot registers early (`SecurityProperties.DEFAULT_FILTER_ORDER`). Concretely: Spring Security's `AuthorizationFilter` would evaluate `.anyRequest().authenticated()` before `JWTAuthFilter` ever ran, so **no bearer token — valid or not — could ever authenticate a protected request.** Fixed by adding `.addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)` to the chain.
  - Updated the class-level Javadoc, which still described the pre-JWT "auth not implemented, permitAll()" state from an earlier walkthrough.
  - `AuthenticationManager` bean (`ProviderManager` wrapping `AppAuthenticationProvider`), `PasswordEncoder` (`BCryptPasswordEncoder`), and `CompromisedPasswordChecker` (`HaveIBeenPwnedRestApiPasswordChecker`) beans are declared but have no caller yet — no `AuthController` exists (see Known limitations).

### `pom.xml`

- Added `io.jsonwebtoken:jjwt-api:0.12.5`, `jjwt-impl:0.12.6` (runtime), `jjwt-jackson:0.12.5` (runtime).

### `src/main/resources/application-{dev,prod}.properties`

- Added `jwt.secret=${JWT_SECRET}`, `jwt.token.expiry.time=${JWT_TOKEN_EXPIRY_TIME}`, `jwt.refresh.token.expiry.time=${JWT_REFRESH_TOKEN_EXPIRY_TIME}` — all environment-variable-backed, no hardcoded secret (`CLAUDE.md` §4). `application-dev.properties` also flipped `ddl-auto` from `update` to `create-drop` (pre-existing uncommitted change, unrelated to auth).

### `src/main/resources/i18n/{messages,messages_ar,messages_en}.properties`

- Added `error.userNotFound` / `error.invalidPassword` keys (all three bundles, consistent), consumed by `AppAuthenticationProvider`.

### `.env.example`

- Added `JWT_SECRET`, `JWT_TOKEN_EXPIRY_TIME`, `JWT_REFRESH_TOKEN_EXPIRY_TIME` with placeholder values (`CLAUDE.md` §4).

### `docs/`

- **`01-project-overview.md`** — documented the new `features/auth/` package and `common/security/`.
- **`04-security.md`** — added an "Authentication (JWT)" section describing the stack above; corrected the "Filter-level 401" paragraph and "Known gaps" list, which claimed `RestAuthenticationEntryPoint.java` exists and is wired in (it does not — see below).
- **`walkthroughs/2026-08-08_rest-401-entry-point.md`** — added a correction note: that walkthrough's `RestAuthenticationEntryPoint.java` was never committed, and the `SecurityConfig.java` that landed is the JWT-auth version in this walkthrough, not the `permitAll()` + `httpBasic` version it described. Kept as a historical record rather than deleted.

## API changes

None — no controller exists yet for the `auth` feature (no register/login/refresh endpoints). `docs/03-api-reference.md` still does not exist.

## Schema changes

No Flyway migration (the project has no Flyway dependency yet; schema is still Hibernate `ddl-auto`-managed — a pre-existing, already-tracked gap, not introduced here). `AppUser` maps to a new `user` table plus a `user_roles` element-collection table (`user_id`, `role`).

## Security impact

- **Every endpoint now requires authentication by default**, except `SecurityConstants.publicApis()` (`/main/hello`, `/api-docs`, `/api-docs/**`, `/swagger-ui.html`, `/swagger-ui/**`) — closes the `CLAUDE.md` §11 gap that `docs/04-security.md` previously tracked as open.
- New roles: `PATIENT`, `DOCTOR`, `CLINIC_ADMIN`, `ADMIN` (`UserRoles`), surfaced as `SimpleGrantedAuthority` via `AppUser.getAuthorities()`. No `@PreAuthorize` role rules exist yet — that's for the first feature endpoint that needs them.
- `jwt.secret` is environment-variable-backed; the app has no fail-fast validation if it's blank/missing at boot (`@Value` alone doesn't enforce non-blank) — `JWTService` would throw only when a token is actually issued/parsed. Worth a `@Validated` `@ConfigurationProperties` follow-up per `CLAUDE.md` §4, not bundled here.
- Passwords are compared via `BCryptPasswordEncoder.matches` — never `String.equals` (`CLAUDE.md` §11).
- No PHI/PII is logged by any of the new classes.

## Configuration

New environment variables (all three profiles use `${...}` placeholders, no defaults baked in): `JWT_SECRET`, `JWT_TOKEN_EXPIRY_TIME`, `JWT_REFRESH_TOKEN_EXPIRY_TIME`. Added to `.env.example`.

## Known limitations / follow-up tasks

- **No `AuthController`** — register/login/refresh endpoints don't exist yet, so `AuthenticationManager` and `JWTService.generateToken`/`generateRefreshToken` are unused in production code paths. This is the natural next slice of `auth`.
- **No JSON 401/403 envelope for filter-level rejections** — `RestAuthenticationEntryPoint` / `AccessDeniedHandler` don't exist; see `docs/04-security.md`.
- **No JWT-specific exception handling** — an expired or malformed bearer token currently produces a `500` (falls through to the generic `@ExceptionHandler(Exception.class)`) instead of a `401`. `JWTAuthFilter` catches the exception and delegates to `HandlerExceptionResolver`, but `HealthCareExceptionHandler` has no `@ExceptionHandler` for `io.jsonwebtoken.JwtException` (or its subtypes) yet.
- **`AuditorAwareImpl` still returns `"System User"`** — it could now read `SecurityContextHolder` (populated by `JWTAuthFilter` for authenticated requests), but wiring that up is left for when the first entity actually needs real `createdBy`/`updatedBy` attribution.
- **Package layout deviates from `CLAUDE.md` §1** — the feature lives at `features/auth/` (with an `enitity` sub-package, a typo for `entity`) rather than `com.elevate.health_care.auth/` as the file lays out. Flagged here rather than silently renamed, since renaming touches every import in the package and wasn't part of the requested auth/JWT review. *(Resolved 2026-08-11 — moved to `auth/` per `CLAUDE.md` §1; see [2026-08-11_auth-feature-refactor.md](2026-08-11_auth-feature-refactor.md).)*
- **No automated tests** for `AppAuthenticationProvider` / `JWTAuthFilter` / `JWTService`. Verification for this walkthrough was `mvn compile` (clean, JDK 26) plus manual code review; no `MockMvc` test exercises the filter chain yet.
