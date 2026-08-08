# 2026-08-08 — Fix broken `messages_en.properties` (English requests got Arabic-bundle content)

## Summary

`src/main/resources/i18n/messages_en.properties` had been added to the tree as an incomplete copy of `messages_ar.properties`: the file header still described it as the "Arabic message bundle", `home.hello` still held the placeholder value `testing hello message` (copied verbatim from `messages_ar.properties`, see `84c824a`), and all six `jakarta.validation.constraints.*` overrides were still in Arabic. Because `ResourceBundleMessageSource` resolves the locale-specific bundle (`messages_en.properties`) before falling back to the base bundle (`messages.properties`), a request with `Accept-Language: en` got the same non-English content as `ar`/the unresolved-locale default, instead of the intended English text (`Hello World`, matching `messages.properties`). Fixed by rewriting the file's content to proper English, matching `messages.properties`.

## Files changed

### `src/main/resources/i18n/`

- **`messages_en.properties`** — corrected:
  - Header comment now describes the English bundle (was: "Arabic message bundle...").
  - `home.hello`: `testing hello message` → `Hello World`.
  - `jakarta.validation.constraints.{NotBlank,NotNull,Email,Size,Past,Pattern}.message`: translated from Arabic back to English, matching `messages.properties` exactly.
  - `error.unexpected` / `error.unauthorized` / `error.forbidden` / `error.validation` were already correct English text and are unchanged.

## API changes

None at the endpoint/DTO level. Observable response content changes for `GET /main/hello`:

- **Before:** `Accept-Language: en` → `{"code":200,"status":"200 OK","message":"testing hello message","data":"testing hello message"}`
- **After:** `Accept-Language: en` → `{"code":200,"status":"200 OK","message":"Hello World","data":"Hello World"}`

Verified with a local `spring-boot:run` instance (port 8099, to avoid disturbing the developer's own IDE-run instance on 8022):

```
Accept-Language: en → {"code":200,"status":"200 OK","message":"Hello World","data":"Hello World"}
Accept-Language: ar → {"code":200,"status":"200 OK","message":"testing hello message","data":"testing hello message"}
```

`ar` still resolves to `testing hello message` — that value is already committed in `messages_ar.properties` (`84c824a`) and is out of scope for this fix (not reported as a bug). `docs/03-api-reference.md` does not exist yet (no real endpoints); `HomeController` is a scratch/dev endpoint, not a documented API surface.

## Schema changes

None.

## Security impact

None. No PHI/PII involved — `home.hello` is a static, non-identifying string.

## Configuration

None.

## Known limitations / follow-up tasks

- `SupportedLocales.DEFAULT` is currently `ARABIC` (pre-existing uncommitted change, unrelated to this fix) — a request with no `Accept-Language` header or an unsupported language now resolves to the Arabic bundle, hence still returns `testing hello message` for the default case. This is unrelated to the bug fixed here (which was specifically about an *explicit* `en` request being ignored) and was left untouched.
- No automated test guards `messages_en.properties` content against this class of copy-paste regression. Per `docs/05-localization.md` "Known limitations," no `MockMvc` test exercises `Accept-Language` yet — add one alongside the first real feature endpoint.
