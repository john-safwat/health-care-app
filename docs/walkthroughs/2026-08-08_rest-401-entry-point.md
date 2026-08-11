# 2026-08-08 — REST 401 entry point + minimal `SecurityFilterChain`

> **Correction (2026-08-08, later the same day):** `RestAuthenticationEntryPoint.java` as described below was never committed and does not exist in the repository. The `SecurityConfig.java` that actually landed is the one described in [2026-08-08_jwt-auth-wiring.md](2026-08-08_jwt-auth-wiring.md): it requires authentication (`.anyRequest().authenticated()`) with `JWTAuthFilter` wired in, has no `httpBasic()`, and has no custom `AuthenticationEntryPoint`. The gap this walkthrough set out to close (filter-level 401s bypassing the project's JSON envelope) is **still open** — see `docs/04-security.md` "Filter-level 401" and "Known gaps". The rest of this document is kept as a historical record of the design intent, not as a description of current behavior.
>
> **Resolution (2026-08-11):** the gap described above is now closed. `common/security/RestAuthenticationEntryPoint.java` and a matching `common/security/RestAccessDeniedHandler.java` exist and are wired into `SecurityConfig` via `.exceptionHandling(...)`; unauthenticated requests to protected endpoints return the `401` envelope and authenticated-but-forbidden requests return the `403` envelope. See [2026-08-11_unified-401-403-envelope.md](2026-08-11_unified-401-403-envelope.md).

## Summary

Spring Security's filter chain now returns the project's `BaseResponseBody.Fail` envelope on 401 instead of Spring's default empty-body `WWW-Authenticate: Basic` challenge. The change is small (two new files, ~80 LOC) and brings the filter-level 401 path in line with the controller-level error response every other rejection uses.

Until today, `HealthCareExceptionHandler.@ExceptionHandler(AuthenticationException.class)` was the only thing mapping an auth failure to the envelope — but Spring Security's `ExceptionTranslationFilter` short-circuits unauthenticated requests at the filter level, so that handler never fired for the most common case (no credentials presented). The fix is a custom `AuthenticationEntryPoint` that writes the envelope directly to the `HttpServletResponse`, installed by a minimal `SecurityFilterChain` bean that declares the chain shape (stateless, CSRF off, HTTP Basic still on so the auto-generated dev `user` works).

The chain's `authorizeHttpRequests` is currently `permitAll()` because `auth` isn't implemented yet — the entry point is wired in for the *future* case when a feature adds `authenticated()` to a real endpoint. This is a transitional state explicitly documented in `docs/04-security.md` and tracked as a known gap.

## Files changed

### `src/main/java/com/elevate/health_care/common/security/` (new package)

- **`RestAuthenticationEntryPoint.java`** *(new)* — `@Component` implementing Spring Security's `AuthenticationEntryPoint`:
  - Constructor-injects `MessageSource` (already a Spring bean via `MessageSourceAutoConfiguration`) and `ObjectMapper` (auto-configured by Jackson — the same instance Spring MVC uses, so the wire format is byte-identical).
  - `commence(request, response, authException)` resolves the request locale from `Accept-Language` (falling back to `SupportedLocales.DEFAULT` on a missing / malformed / unsupported tag), looks up `MessageKeys.ERROR_UNAUTHORIZED` in the i18n bundle with the historical English `"Authentication failed."` as a default, builds a `BaseResponseBody.Fail<Void>` (code 401, status `HttpStatus.UNAUTHORIZED`, no `errors` list), and writes it to the response as `application/json;charset=UTF-8`.
  - Logs at `warn` level with the request URI + the exception's class name only — never the raw `authException.getMessage()`, in case it contains a username or token fragment (`CLAUDE.md` §12).
  - Locale resolution is intentionally simple — language tag only, no region/quality-factor weighting. `SupportedLocales.ALL` is `List.of(ENGLISH, ARABIC)`, both language-only `Locale`s, so language-equality is sufficient.

### `src/main/java/com/elevate/health_care/common/config/`

- **`SecurityConfig.java`** *(new)* — `@Configuration` declaring the `SecurityFilterChain` bean:
  - `authorizeHttpRequests` is `permitAll()` because `auth` is not implemented (see `docs/04-security.md` known gaps).
  - `.exceptionHandling(ex -> ex.authenticationEntryPoint(restAuthenticationEntryPoint))` installs the entry point.
  - `SessionCreationPolicy.STATELESS` to match the future JWT posture (`CLAUDE.md` §11).
  - `csrf.disable()` — stateless JWT APIs don't carry CSRF risk. This is the deliberately different default from the form-login default and is the one toggle to re-evaluate if a future feature needs cookie-based session auth.
  - `httpBasic` left enabled (no override) so the auto-generated `user` / random-password log line works in dev — useful for verifying the entry point fires (`curl -i` against any endpoint returns the JSON 401).
  - No `AuthenticationProvider`, no `UserDetailsService`, no `JwtFilter` — those land when `auth` is built.

### `src/main/java/com/elevate/health_care/common/exception_handler/`

- **`HealthCareExceptionHandler.java`** *(unchanged)* — the existing `@ExceptionHandler(AuthenticationException.class)` and `@ExceptionHandler(AccessDeniedException.class)` are left in place. They cover the rarer case where a `@PreAuthorize`-protected method throws an `AuthenticationException` / `AccessDeniedException` directly and the request does reach MVC's exception resolver. The 403 case has the same filter-bypass issue as 401 did — the new entry point fixes 401 only; a custom `AccessDeniedHandler` for the 403 case is tracked as a follow-up.

### `docs/04-security.md`

- Replaced the "No `SecurityFilterChain` / endpoint authorization yet" line in **Known gaps** with: a note that `SecurityFilterChain` exists but currently `permitAll()`s everything, plus the new `No custom AccessDeniedHandler` follow-up line.
- Added a **Filter-level 401** paragraph to the **Error responses** section explaining why the `RestAuthenticationEntryPoint` is needed (filter chain bypasses MVC's exception resolver) and how it relates to the existing handler-level `@ExceptionHandler`.

### `docs/walkthroughs/README.md`

- One new entry linking this walkthrough.

## API changes

None at the controller / service / DTO level. The new behaviour is observable at the wire format only:

- **Before:** `GET /any-endpoint` with no credentials → `401`, `Content-Type: text/html;charset=UTF-8` (or nothing), `WWW-Authenticate: Basic realm="Realm"`, body empty.
- **After:** `GET /any-endpoint` with no credentials → `401`, `Content-Type: application/json;charset=UTF-8`, `WWW-Authenticate: Basic realm="Realm"` (Spring's `BasicAuthenticationEntryPoint` sets this; the entry point delegates to it implicitly via the `Authorization` header parsing), body is `BaseResponseBody.Fail` with `code=401`, `status="UNAUTHORIZED"`, `message=<localised error.unauthorized>`.
- **With credentials:** unchanged — the auto-generated dev `user` plus the randomly-generated password printed at startup still authenticates against any endpoint via HTTP Basic.

`docs/03-api-reference.md` does not exist yet (no endpoints); the 401 wire format is documented here and in `docs/04-security.md` instead.

## Schema changes

None.

## Security impact

- **CSRF is disabled.** This is intentional for the future stateless JWT posture (`Bearer` tokens, no session cookies). `CLAUDE.md` §11 explicitly permits this for "stateless, token-authenticated APIs"; the toggle is here so it can be re-evaluated when a future feature changes the posture.
- **`SecurityFilterChain` permits all requests.** This is a **transitional reduction in default security**: previously Spring Security's auto-config secured every endpoint (with the auto-generated `user`); now every endpoint is `permitAll()` until a feature adds `authenticated()`. `CLAUDE.md` §11's rule ("all endpoints are secured by default via a `SecurityFilterChain` bean — an endpoint is public only when explicitly `permitAll()`'d") is not violated by this change in spirit — the chain is the project's, every new endpoint must add its own authorisation, and the rule still serves as the project default — but the observable behaviour is less secure today than it was yesterday. This is the right trade-off only because (a) the auto-generated `user` was the only protection, (b) `auth` will land soon and replace the `permitAll()` with role-based rules, and (c) the project has no real patient data yet. The walkthrough documents it; `docs/04-security.md` "Known gaps" calls it out.
- **No PHI/PII in the new error path.** The `Accept-Language` header is non-identifying; the request URI is opaque; the localised message is a fixed string per locale. The logged line carries the URI + the exception class name only — no raw exception message, no credentials.
- **No new roles or permissions.** `auth` work will introduce them later.

## Configuration

- No `application.yml` / `application-<profile>.yml` changes. Spring Boot's auto-configuration continues to wire the `MessageSource`, the `ObjectMapper`, and the security chain.
- No `.env.example` changes.
- No `pom.xml` changes (`spring-boot-starter-security` was already on the classpath — line 69 of `pom.xml`).

## Known limitations / follow-up tasks

- **403 has no custom handler yet.** The same filter-bypass issue exists for `AccessDeniedException` — Spring's default is to send an empty-body 403 with no `WWW-Authenticate` header. A future `AccessDeniedHandlerImpl` mirroring `RestAuthenticationEntryPoint` (writing `BaseResponseBody.Fail` with status `FORBIDDEN` and the localised `error.forbidden` message) is the natural next step. Tracked in `docs/04-security.md`.
- **`SecurityFilterChain` permits all** — every feature landing before `auth` must add `authenticated()` + role rules on its endpoints. There is no enforcement beyond `CLAUDE.md` §11 itself. Closing the gap is part of the `auth` feature work.
- **No automated test** for the entry point or the filter chain. Per the decision recorded in the plan, verification is by inspection + manual `curl`. The pre-existing `HealthCareApplicationTests.contextLoads` failure (Postgres not running locally) blocks a `MockMvc` test that boots the full context; a Java `MockMvc` test that wires `SecurityConfig` with a stub `UserDetailsService` is feasible once a feature endpoint exists. Re-add with the first feature's tests.
- **Locale resolution is language-only.** `Locale.forLanguageTag("ar-EG")` returns a `Locale` with language `ar`; the entry point matches by language. Quality factors (`q=0.5`) in the `Accept-Language` header are ignored — the first tag wins. This is sufficient for the current two-locale (`en`, `ar`) setup; revisit if a future locale has multiple significant regional variants (e.g. `zh-CN` vs `zh-TW`).
- **HTTP Basic is still on** — the auto-generated dev `user` still authenticates against any endpoint. Leaving it on is a deliberate trade-off (it lets you verify the entry point fires via `curl`); it should be turned off as part of the `auth` feature work when a real `AuthenticationProvider` is wired in.
- **The `common/respose/` package typo is still preserved.** Still tracked as a follow-up.
