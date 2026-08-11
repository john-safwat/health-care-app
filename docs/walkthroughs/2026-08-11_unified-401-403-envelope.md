# 2026-08-11 — Unified filter-level 401/403 response envelope

## Summary

Closed the last remaining error-format inconsistency: filter-level security rejections (requests rejected by Spring Security **before** they reach MVC's exception resolver) now return the same `BaseResponseBody.Fail` envelope as every controller and the `@RestControllerAdvice`. Before this change, an unauthenticated request to a protected endpoint got Spring's default **empty-body** response (a `403` when no `httpBasic`/`formLogin` is configured), which broke the uniform `{code, status, message}` contract every other error path uses — and would have surfaced on every upcoming feature (`specialty`, `patient`, `doctor`, …) that adds protected endpoints.

Added `common/security/RestAuthenticationEntryPoint.java` (writes the 401 envelope) and `common/security/RestAccessDeniedHandler.java` (writes the 403 envelope), wired into `SecurityConfig` via `.exceptionHandling(...)`. Both resolve the localized message through the same `MessageSource` + `Accept-Language` path as `HealthCareExceptionHandler`, and log only the request path (no PHI).

This was the top-priority item after the `auth` feature; it is also the reason the pre-existing `docs/walkthroughs/2026-08-08_rest-401-entry-point.md` "still open" correction is now closed.

## Files changed

### `src/main/java/com/elevate/health_care/common/security/`

- **`RestAuthenticationEntryPoint.java`** *(new)* — `@Component implements AuthenticationEntryPoint`. `commence(...)` resolves the request locale (`RequestContextUtils.getLocale`), builds `BaseResponseBody.fail(HttpStatus.UNAUTHORIZED, error.unauthorized, null)` via `MessageSource` (English default fallback, identical to the advice), and writes it as `application/json;charset=UTF-8` using the Boot-configured Jackson 3 `tools.jackson.databind.ObjectMapper`. Logs a `warn` with only the servlet path.
- **`RestAccessDeniedHandler.java`** *(new)* — `@Component implements AccessDeniedHandler`. Same shape for `HttpStatus.FORBIDDEN` + `error.forbidden`.

### `src/main/java/com/elevate/health_care/common/config/`

- **`SecurityConfig.java`** — added `.exceptionHandling(exception -> exception.authenticationEntryPoint(restAuthenticationEntryPoint).accessDeniedHandler(restAccessDeniedHandler))`; both collaborators injected via the existing `@RequiredArgsConstructor`.

### `src/test/java/com/elevate/health_care/auth/`

- **`AuthFlowIntegrationTest.java`** — three new tests (now 9 total):
  - `protectedEndpoint_withoutToken_returns401Envelope` — `GET /v1/patients` (any non-public path) with no credentials → `401` + envelope (`code:401`, non-empty `message`). Exercises the real entry-point path.
  - `protectedEndpoint_withGarbageToken_returns401Envelope` — same path with `Authorization: Bearer not-a-real-token` → `401` envelope (this path goes through `JWTAuthFilter` → `HandlerExceptionResolver` → `@ExceptionHandler(JwtException)`).
  - `accessDeniedHandler_writes403Envelope` — direct invocation of `RestAccessDeniedHandler.handle(...)` with a `MockHttpServletRequest`/`MockHttpServletResponse`, asserting `403` + envelope. A direct call is used because no role-based authorization rules exist yet, so a real endpoint can't trigger 403 today.

### `docs/`

- **`04-security.md`** — replaced the "partially fixed" filter-level paragraph with the full three-path description (JWT errors via advice, unauthenticated via entry point, forbidden via access-denied handler); known-gaps list updated (entry-point gap closed; noted that 403 can't be triggered by a real endpoint until role rules land).
- **`03-api-reference.md`** — documented the `401`/`403` failure-envelope behavior for protected endpoints.
- **`01-project-overview.md`** — `common/security/` inventory updated with the two new writers.
- **`2026-08-08_rest-401-entry-point.md`** — the "still open" correction is amended: the gap is now closed by the classes built today.
- **`walkthroughs/README.md`** — new index entry.

## API changes

None — no endpoint added, removed, or altered. Behavior change only: filter-level rejections return the JSON envelope (`401` for unauthenticated, previously Spring's default empty `403`) instead of an empty body. `docs/03-api-reference.md` updated.

## Schema changes

None.

## Security impact

- Unauthenticated requests to protected endpoints now consistently return `401` with the localized envelope (before: empty-body `403` — an information leak of *which* paths are protected vs. missing, and a format break).
- Authenticated-but-forbidden requests return `403` with the envelope (path is ready for the first role-based rules).
- Both writers log only the servlet path; no headers, bodies, or user identifiers (`CLAUDE.md` §11/§12).

## Configuration

None — no new properties or environment variables.

## Known limitations / follow-up tasks

- The 403 handler is not yet exercised by a real endpoint because no `@PreAuthorize` / role matchers exist; it is covered by a direct unit-style invocation and will get an end-to-end test with the first role-protected feature (`specialty`/`doctor`/`clinic`).
- `RestAccessDeniedHandler` and `RestAuthenticationEntryPoint` duplicate a little of `HealthCareExceptionHandler`'s message-resolution logic; acceptable at this size, worth revisiting if a third writer appears.
- HTTP Basic is off; the `WWW-Authenticate` challenge header is deliberately not set (Bearer-only API) — matches the pre-existing decision.
