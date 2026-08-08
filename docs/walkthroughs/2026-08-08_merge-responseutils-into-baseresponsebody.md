# 2026-08-08 — Merge `ResponseUtils` into `BaseResponseBody`; dedupe builder boilerplate

## Summary

`common/respose/` held two files that only ever existed together: `BaseResponseBody.java` (the sealed `Success`/`Fail` records + their hand-written `Builder<T>`s) and `ResponseUtils.java` (three static factories: `success`, `fail`, `toResponseEntity`). They were merged into a single `BaseResponseBody.java`; `ResponseUtils.java` was deleted. Java sealed interfaces can carry static methods, so the factories moved onto `BaseResponseBody` itself with unchanged signatures and behaviour. Separately, `Success.Builder<T>` and `Fail.Builder<T>` had duplicated the same `code`/`status`/`message` fields and fluent setters; a small package-visible generic base `BaseResponseBody.Builder<T, B extends Builder<T, B>>` now holds those three shared fields/setters (self-typed via the standard CRTP bound so chained calls keep returning the concrete builder subtype), and each record's builder extends it and adds only its own field (`data` / `errors`).

## Files changed

**`common/respose/`**
- `BaseResponseBody.java` *(modified)* — gained `success(T, String, HttpStatus)`, `fail(HttpStatus, String, List<String>)`, `toResponseEntity(BaseResponseBody<T>)` as static interface methods (moved from `ResponseUtils`, signatures unchanged); gained the shared `Builder<T, B>` base class; `Success.Builder<T>` / `Fail.Builder<T>` now extend it instead of redeclaring `code`/`status`/`message`.
- `ResponseUtils.java` *(deleted)* — its three methods now live on `BaseResponseBody`.

**Call sites** (import + call-site rename only, no logic change):
- `HomeController.java` — dropped the unused `ResponseUtils` import (it never called it) and the unused Spring `@ResponseBody` import found while touching the file.
- `common/security/RestAuthenticationEntryPoint.java` — `ResponseUtils.fail(...)` → `BaseResponseBody.fail(...)`.
- `common/exception_handler/HealthCareExceptionHandler.java` — the four `ResponseUtils.toResponseEntity(ResponseUtils.fail(...))` call sites → `BaseResponseBody.toResponseEntity(BaseResponseBody.fail(...))`.

## API changes

None. No endpoint's request/response shape, status code, or wire format changed — this is an internal reorganization of one common-package utility. `docs/03-api-reference.md` does not exist yet (no endpoints).

## Schema changes

None.

## Security impact

None. No new role/permission/PHI-adjacent field. Updated stale `ResponseBody.Fail` / `ResponseUtils.Fail` references in `docs/04-security.md` to the current `BaseResponseBody.Fail` name while touching that doc (drive-by fix — those were already stale from the earlier, uncommitted `ResponseBody` → `BaseResponseBody` rename in the working tree, not something introduced by this change).

## Configuration

None.

## Known limitations / follow-ups

- **Pre-existing, unrelated compile error left untouched.** `HomeController.java:27` (`hello()`) returns the builder's `Success<Object>` directly instead of wrapping it in `ResponseEntity.ok(...)`, and the diamond-inferred `<T>` collapses to `Object`. This predates this change (confirmed via `git diff` against `HEAD` — the whole method body was already uncommitted working-tree state) and was already flagged as in-progress WIP to leave alone. Everything else in the tree compiles clean under JDK 26 (`./mvnw -o -fae compile`).
- **`common/respose/` package typo still preserved** — tracked since [2026-08-07_error-response-envelope.md](2026-08-07_error-response-envelope.md) and [2026-08-08_kotlin-to-java-conversion.md](2026-08-08_kotlin-to-java-conversion.md); not touched here, same rationale (renaming it touches every call site and is a separate, deliberate change).
- Earlier walkthroughs (`2026-08-07_error-response-envelope.md`, `2026-08-08_kotlin-to-java-conversion.md`, `2026-08-08_response-body-builders.md`, `2026-08-08_i18n-localization-foundation.md`, `2026-08-08_rest-401-entry-point.md`) describe `ResponseUtils` as a separate class because that was accurate at the time they were written; they are left as historical records and not rewritten.
