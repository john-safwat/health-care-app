# 2026-08-08 — Localization (i18n) foundation

## Summary

Added a header-driven localization foundation for the currently pre-feature backend: English (default) and Arabic system messages (unhandled/auth/access-denied/validation errors) resolved from `Accept-Language`, automatic localization of standard Jakarta Bean Validation constraint messages (`@NotBlank`, etc.) through the same message bundles, and a documented (not yet implemented) pattern plus a small reusable helper for translating future domain data (e.g. a doctor specialty name). `spring-boot-starter-validation` — previously missing from the classpath entirely (flagged as a follow-up in [2026-08-07_error-response-envelope.md](2026-08-07_error-response-envelope.md)) — was added as a prerequisite; without it, `@Valid`/Jakarta Bean Validation does not activate at all, regardless of localization.

The locale-resolution mechanism (Spring's `LocalValidatorFactoryBean` wrapping message interpolation with `LocaleContextHolder`-aware resolution, and `MessageSourceMessageInterpolator` substituting `{jakarta.validation.constraints.*.message}` placeholders via the app's `MessageSource`) was verified against the actual Spring Framework 7 / Spring Boot 4.1 source (`LocalValidatorFactoryBean`, `LocaleContextMessageInterpolator`, `ValidationAutoConfiguration`, `MessageInterpolatorFactory`, `MessageSourceMessageInterpolator`) before implementing, rather than assumed.

## Files changed

### `pom.xml`

- Added `spring-boot-starter-validation` (no explicit version — matches the existing starters, resolves to `4.1.0` via the parent BOM). Pulls in `hibernate-validator:9.1.0.Final` and `jakarta.validation-api:3.1.1`, confirmed via `./mvnw dependency:tree` to have been completely absent before this change.

### `common/i18n/` (new package)

- **`SupportedLocales.java`** — `ENGLISH`, `ARABIC`, `DEFAULT` (`en`), `ALL`. Single source of truth referenced by the resolver bean, docs, and tests.
- **`MessageKeys.java`** — string constants for the 4 system message keys, to prevent typo drift between `HealthCareExceptionHandler` and the `.properties` bundles.

### `common/util/`

- **`TranslationResolver.kt`** — generic `resolve(translations: Map<String, T>, locale, defaultLocale = SupportedLocales.DEFAULT): T?` for future domain-data translation lookups (see `docs/05-localization.md`). *(Later retired on 2026-08-08 — no feature has yet owned translatable domain data, and the locale-suffixed-column translation logic is small enough to re-derive in a mapper when the first feature needs it. The pattern itself is still documented in `docs/05-localization.md`; re-introduce the helper only if a second feature needs the same lookup. Its companion `TranslationResolverTest.kt` was deleted at the same time.)*

### `common/config/`

- **`LocalizationConfig.java`** — `@Configuration` with a `LocaleResolver` bean (`AcceptHeaderLocaleResolver`, default `en`, restricted to `SupportedLocales.ALL`).

### `src/main/resources/`

- **`application.properties`** — added `spring.messages.basename=i18n/messages`, `spring.messages.encoding=UTF-8`, `spring.messages.fallback-to-system-locale=false`.
- **`i18n/messages.properties`** (new, English/default) and **`i18n/messages_ar.properties`** (new, Arabic) — the 4 system message keys, plus overrides for the standard Jakarta constraint keys `NotBlank`/`NotNull`/`Email`/`Size`/`Past`/`Pattern`.

### `common/exception_handler/`

- **`HealthCareExceptionHandler.java`** *(converted from Kotlin in [2026-08-08_kotlin-to-java-conversion.md](2026-08-08_kotlin-to-java-conversion.md))* — constructor-injected `MessageSource`; every `@ExceptionHandler` method gained a `Locale locale` parameter (a directly-resolvable Spring MVC handler-method argument) and resolves its message via `messageSource.getMessage(key, null, <previous hardcoded text>, locale)`. The historical English string is passed as the fallback `defaultMessage`, so a missing/malformed key degrades gracefully instead of throwing.

### Tests

- **`common/util/TranslationResolverTest.kt`** *(deleted 2026-08-08 alongside the helper it covered — see `BaseEntity` walkthrough)*.
- **`common/exception_handler/HealthCareExceptionHandlerTest.kt`** *(deleted 2026-08-08 alongside the Kotlin→Java conversion — re-add a Java `MockMvc` test alongside the first feature endpoint, per the existing follow-up at the bottom of this walkthrough and the conversion walkthrough).*

## API changes

None — no endpoints exist yet. The **error envelope's `message` field** (`ResponseUtils.Fail`) is now language-dependent based on the caller's `Accept-Language` header; the shape is unchanged. `docs/03-api-reference.md` still doesn't exist (no endpoints yet).

## Schema changes

None.

## Security impact

No new roles/permissions/PHI-adjacent fields. See the added note in [04-security.md](../04-security.md#error-responses--no-leakage-to-the-client): translated messages carry no additional detail versus the previous hardcoded English text, and `Accept-Language` is a non-PHI header. No change to the "no PHI in logs/URLs" rules.

## Configuration

- New `application.properties` keys: `spring.messages.basename`, `spring.messages.encoding`, `spring.messages.fallback-to-system-locale`. No new environment variables — message bundles are static classpath resources, not environment-specific, so `.env.example` is unchanged.

## Known limitations / follow-up tasks

- No `MockMvc` end-to-end test exercises `Accept-Language` through a real `@RestController` — none exist yet. Add one alongside the first feature endpoint.
- No stored per-user language preference; locale comes from the header on every request. Revisit once `auth`/patient profiles exist (tracked in `docs/05-localization.md`).
- The domain-data translation pattern (locale-suffixed columns, e.g. `name_en`/`name_ar`, resolved via a mapper-level helper in the mapper) is documented in `docs/05-localization.md` but intentionally not implemented — no real feature owns translatable content yet. Follow it, don't re-derive a new pattern, when one does. (Revised from an earlier sibling-`<Entity>Translation`-table design after further discussion — suffixed columns avoid an unjustified join given only two fixed locales are supported. `TranslationResolver.kt` was originally created as a small reusable helper for this pattern but has since been retired since no feature has needed it; reintroduce it only if a second feature needs the same lookup.)
- `ResponseUtils.success(...)`'s default `message` parameter is still a hardcoded English string; future controllers should pass an explicit, localized message rather than relying on that default.
