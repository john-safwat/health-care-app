# 2026-08-07 — Error response envelope (`ResponseUtils`) + exception handler refactor

## Summary

Standardised the application's response envelope on the `ResponseUtils` sealed class (`Success` / `Fail`) and refact `HealthCareExceptionHandler` to emit `ResponseUtils.Fail` for every handled exception. The previous handler referenced symbols that did not exist on the classpath (`BaseResponse`, `ErrorResponseDto`, and `io.jsonwebtoken` types) and therefore could not compile; this refactor makes it build and gives every error a consistent shape.

## Files changed

### `common/respose/` (package misspelling retained to keep the diff focused — see Follow-ups)

- **`ResponseUtils.kt`** — restructured into a `sealed class` with `Success<T>` (carries `data`) and `Fail<T>` (carries `errors`) subclasses. `code`, `status`, `message` are `abstract` on the base; `code` is derived from `status.value()` via the `success()` / `created()` / `fail()` companion factories so callers can never pass a `code` that disagrees with the `HttpStatus`. Added `toResponseEntity()` for thin controllers. Kept `@JsonInclude(NON_NULL)` so null `data`/`errors` are omitted from the body.

### `common/exception_handler/`

- **`HealthCareExceptionHandler.kt`** — every handler now returns `ResponseEntity<ResponseUtils<Any?>>` via `ResponseUtils.fail(status = ..., message = ..., errors = ...).toResponseEntity()`.
  - Generic `Exception` → `500` with a generic client message; the exception is logged server-side only (SLF4J) with the request path — never in the body (CLAUDE.md §10 / §11).
  - `AuthenticationException` → `401`; `AccessDeniedException` → `403`; `MethodArgumentNotValidException` → `400` with field/default messages collected into `errors: List<String>`.
  - Logging uses `org.slf4j.LoggerFactory` directly (top-level `private val log`), not Lombok `@Slf4j`, because Lombok does not process Kotlin sources.
  - **Removed** the `ExpiredJwtException` / `JwtException` handlers: the `io.jsonwebtoken` (`jjwt`) dependency is not on the classpath, so they would not compile. Re-add when the JWT dependency and `auth` land (see Follow-ups).

## API changes

No endpoint added/removed. The **error response shape** for any handled exception is now:

```json
{
  "code": 404,
  "status": "NOT_FOUND",
  "message": "…",
  "errors": ["field error message", "…"]
}
```

`data` is omitted on failures; `errors` is omitted when null (e.g. non-validation errors). `docs/03-api-reference.md` does not exist yet; the envelope will be documented there on first endpoint work.

## Schema changes

None.

## Security impact

- Error responses no longer echo `exception.toString()`, stack traces, or raw exception messages to the client (the previous generic handler did). This closes a potential PHI/stack-trace leak vector (CLAUDE.md §10 / §11). The detail is logged server-side instead.
- Request paths logged are opaque resource identifiers only (CLAUDE.md §11 — no PHI in URLs).

## Configuration

None.

## Known limitations / follow-up tasks

- **JWT exception handlers removed.** Re-add `@ExceptionHandler(ExpiredJwtException::class)` / `@ExceptionHandler(JwtException::class)` once the `jjwt` dependency is added to `pom.xml` and `auth` is wired up.
- **`ProblemDetail` (RFC 7807) vs. `ResponseUtils.Fail`.** CLAUDE.md §10 mandates `ProblemDetail` produced from the global handler for thrown exceptions. `ResponseUtils.Fail` currently serves as both the success/fail *wrapper* and the error *envelope*. Decide: keep `ResponseUtils.Fail` as the wrapper and standardise thrown-exception errors on `ProblemDetail`, or extend `Fail` to carry `timestamp`/`path` (the old `ErrorResponseDto` had both) and converge on a single envelope. Open.
- **Package misspelling.** `common/respose` should be `common/response`; rename across `ResponseUtils.kt` and the handler import when the tree is otherwise quiet.
- **`spring-boot-starter-validation`** is not present in `pom.xml`; `MethodArgumentNotValidException` is available via `spring-boot-starter-webmvc`, but bean-validation annotations (`@Valid`, `@NotBlank`, …) won't activate until the validation starter is added. Tracked separately.