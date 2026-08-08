# 2026-08-08 — Hand-written builders on `ResponseBody.Success` and `ResponseBody.Fail`

## Summary

Added public static inner `Builder<T>` classes to both `ResponseBody` records. They are additive — the existing `ResponseUtils.success(...)` / `.fail(...)` / `.toResponseEntity(...)` factories are unchanged and remain the primary public API. The builders are for the rarer case where a controller wants to construct a response across multiple conditional branches rather than via a single positional call.

Hand-written, not Lombok `@Builder`. CLAUDE.md §18 lists `@Builder` as a deliberate Lombok annotation, but for a generic record on a central type (the only envelope the app sends to clients), having the construction logic visible in 30 lines of plain Java — with the `<T>` type parameter explicitly preserved on `Builder<T>` — is more useful than the boilerplate the builder removes. Lombok `@Builder` on a generic record sometimes produces a `Builder` whose type parameter signature is `<?>` (raw-ish) instead of `<T>`; the hand-written version doesn't have that surprise.

## Files changed

### `src/main/java/com/elevate/health_care/common/respose/`

- **`ResponseBody.java`** *(modified)*:
  - `Success<T>(int code, HttpStatus status, String message, T data)` gains a public static inner class `Success.Builder<T>` with:
    - private fields matching the record's components, defaulting `code = 0` and the rest to `null`;
    - a private no-arg constructor;
    - a static `<T> Builder<T> builder()` factory;
    - fluent setters `code(int)`, `status(HttpStatus)`, `message(String)`, `data(T)`, each returning `this` (`Builder<T>`) for chaining;
    - a terminal `build()` returning `new Success<>(code, status, message, data)`.
  - `Fail<T>(int code, HttpStatus status, String message, List<String> errors)` gains the same shape: `Fail.Builder<T>` with `code / status / message / errors(List<String>)` setters and a `build()` returning `new Fail<>(...)`. The `errors` field is `List<String>`, not `List<T>` — validation messages are always strings regardless of the response payload type, so the builder doesn't propagate `<T>` into the error-collection slot.
  - The records themselves are unchanged — canonical constructors, accessors, and `@JsonInclude(NON_NULL)` inheritance are all preserved.
  - Class-level javadoc updated to mention the new builders as an alternative construction path.

- **`ResponseUtils.java`** *(javadoc only — no code change)*:
  - Class-level javadoc gained a paragraph pointing at `ResponseBody.Success.<T>builder()...build()` / `ResponseBody.Fail.<T>builder()...build()` for callers that prefer incremental construction. The three static methods (`success`, `fail`, `toResponseEntity`) and their signatures are unchanged.

### `docs/walkthroughs/2026-08-08_kotlin-to-java-conversion.md`

- The "API changes: None at the call-site level" section now has a one-paragraph follow-up pointer to this walkthrough. The "None" claim is still true at the call-site level — no existing code changed — but the new walkthrough documents the additive builders.

## API changes

**Additive, not breaking.** Existing call sites are unchanged:

- `ResponseUtils.success(data, message, status)` — unchanged
- `ResponseUtils.fail(status, message, errors)` — unchanged
- `ResponseUtils.toResponseEntity(body)` — unchanged
- `ResponseBody.Success<T>(code, status, message, data)` canonical constructor — unchanged
- `ResponseBody.Fail<T>(code, status, message, errors)` canonical constructor — unchanged

**New surface:**

- `ResponseBody.Success.<T>builder()` returns `ResponseBody.Success.Builder<T>`
- `ResponseBody.Success.Builder<T>#code(int)`, `status(HttpStatus)`, `message(String)`, `data(T)` — each returns `this`
- `ResponseBody.Success.Builder<T>#build()` returns `ResponseBody.Success<T>`
- The same four-method pattern on `ResponseBody.Fail.Builder<T>` (with `errors(List<String>)` instead of `data(T)`)

## Schema changes

None. The records' component shape is unchanged. The builders produce the same `Success<T>` / `Fail<T>` instances that the canonical constructor and the static factories already produce. Wire format is byte-identical.

## Security impact

None. The builders are pure construction; no logging, no auth, no PHI handling changes. (The PHI'd-by-construction is the same as before — the exception handler populates `Fail.message` from the i18n message bundle, never from raw exception text, regardless of how the `Fail` was constructed.)

## Configuration

None.

## Known limitations / follow-up tasks

- **No builder validation.** `Builder#build()` does not check that `status` is non-null, that `message` is non-blank, or that `code` matches `status.value()`. The same is true of the canonical constructor and the `ResponseUtils` static factories — validation lives at the call site (in the exception handler, in future controllers). If the project later adopts Bean Validation on response bodies, the cleanest place to put it is on the records' canonical constructors (a `compact constructor` is the Java idiom for that), not in the builder.
- **The builders are not symmetric with the static factories.** A caller using `ResponseUtils.success(data, message, status)` cannot accidentally derive the `code` from `status` for a `Fail` — but a caller using `Fail.builder()` can pass `code` and `status` independently. The two paths can produce a `Fail` whose `code` does not match `status.value()`. The static factories guard against this; the builders do not. This is the standard trade-off for the builder pattern (flexibility vs. safety) and matches the project's CLAUDE.md §7 stance on DTOs being records with no internal validation.
- **No `equals` / `hashCode` / `toString` on `Builder`.** Records get these for free; their inner `Builder` classes don't need them (one-shot construction helper, not a value type). If a future test wants to assert on a builder's state, that's a sign the builder is leaking into tests — fix by asserting on the built record, not the builder.
- **No `Builder<T>` is exposed on `ResponseUtils` itself.** The class is a small static-factory holder; making it a builder would conflate "the envelope can be built incrementally" with "the factory class is a builder", which is not what the request asked for. If a future controller wants to construct a `ResponseEntity` across multiple steps, the right shape is a `ResponseEntityBuilder` on the Spring side, not on `ResponseUtils`.
- **The `common/respose/` package typo is still preserved.** Tracked as a follow-up in the [2026-08-08 Kotlin→Java conversion walkthrough](2026-08-08_kotlin-to-java-conversion.md).
