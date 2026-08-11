# Localization (i18n)

## Supported locales

Arabic (`ar`, default) and English (`en`) — defined in [`common/i18n/SupportedLocales.java`](../src/main/java/com/elevate/health_care/common/i18n/SupportedLocales.java) (`SupportedLocales.ALL` / `SupportedLocales.DEFAULT`). This is the single source of truth: the `LocaleResolver` bean, this doc, and tests all reference it. To add a locale:

1. Add the `Locale` to `SupportedLocales.ALL`.
2. Add `src/main/resources/i18n/messages_<lang>.properties` with (at least) the keys listed below.
3. No code change needed beyond that — the exception handler and Bean Validation both resolve through the same `MessageSource`.

## Locale resolution

Resolved from the `Accept-Language` request header only (no query param, no stored user preference yet — see Known limitations). [`common/config/LocalizationConfig.java`](../src/main/java/com/elevate/health_care/common/config/LocalizationConfig.java) registers an `AcceptHeaderLocaleResolver` bean restricted to `SupportedLocales.ALL`, defaulting to `SupportedLocales.DEFAULT` (`ar`) when the header is missing or requests an unsupported language (e.g. `fr`). A custom bean is required here — Boot's `spring.mvc.locale` property can only set the default locale, not restrict which locales are accepted — but message-bundle lookup itself (`spring.messages.*` in `application.properties`) is left to Boot's `MessageSourceAutoConfiguration`, not a hand-rolled `MessageSource` bean (CLAUDE.md §14).

Spring MVC's `DispatcherServlet` calls this resolver at the start of every request and populates `LocaleContextHolder`/the request's `Locale`, so any `@ExceptionHandler` or `@RequestMapping` method can simply declare a `Locale` parameter (Spring resolves it automatically — see `HealthCareExceptionHandler`) instead of reading the header manually.

## System messages

[`common/exception_handler/HealthCareExceptionHandler.java`](../src/main/java/com/elevate/health_care/common/exception_handler/HealthCareExceptionHandler.java) resolves every client-facing message via constructor-injected `MessageSource`, keyed by [`common/i18n/MessageKeys.java`](../src/main/java/com/elevate/health_care/common/i18n/MessageKeys.java):

| Key | English default |
|---|---|
| `error.unexpected` | An unexpected error occurred. |
| `error.unauthorized` | Authentication failed. |
| `error.forbidden` | Access denied: you don't have permission to access this resource. |
| `error.validation` | Validation Error |

Each call passes the historical English string as the `defaultMessage` argument (`messageSource.getMessage(key, args, defaultMessage, locale)`), so a missing/malformed key degrades to that text instead of throwing `NoSuchMessageException` and turning a handled error into a second unhandled one.

`BaseResponseBody` itself is unchanged and stays generic — its `message` field is a plain `String`; producing a localized value is the caller's responsibility. Future controllers that call `BaseResponseBody.success(...)` with a business message should resolve it the same way (`messageSource.getMessage(...)` with a `Locale` parameter), not rely on the method's hardcoded default parameter.

## Business & domain message keys

`MessageKeys` (`common/i18n/MessageKeys.java`) holds every key used by controllers and services; each is defined in all three bundles (`messages.properties`, `messages_en.properties`, `messages_ar.properties`). In addition to the four system-message keys above:

| Key | English default |
|---|---|
| `home.hello` | Hello World |
| `patient.profile.fetched` / `patient.profile.updated` | Patient profile retrieved/updated successfully. |
| `error.patientProfileNotFound` | Patient profile not found. |
| `doctor.profile.fetched` / `doctor.profile.updated` | Doctor profile retrieved/updated successfully. |
| `doctor.availability.fetched` / `doctor.availability.updated` | Availability schedule retrieved/updated successfully. |
| `doctor.found` / `doctor.search.results` | Doctor retrieved successfully. / Search results returned successfully. |
| `specialty.list.fetched` | Specialties retrieved successfully. |
| `specialty.created` / `specialty.updated` | Specialty created/updated successfully. |
| `error.doctorNotFound` / `error.specialtyNotFound` | Doctor profile not found. / Specialty not found. |
| `error.specialtyAlreadyExists` | A specialty with this name already exists. |
| `error.specialtyInUse` | Specialty is in use by one or more doctors and cannot be deleted. |
| `doctor.availability.invalidRange` | startTime must be before endTime. |

The convention: `error.*` for exception messages, a feature-prefixed noun for business success messages, and a feature-prefixed descriptive key for domain-specific validation messages (see below).

## Bean Validation messages (`@NotBlank`, etc.)

`spring-boot-starter-validation` is required for `@Valid`/Jakarta Bean Validation to work at all (it was previously missing — see the follow-up in [2026-08-07_error-response-envelope.md](walkthroughs/2026-08-07_error-response-envelope.md)). Once present, Boot's `ValidationAutoConfiguration` wires the application's `MessageSource` into `LocalValidatorFactoryBean` automatically (no extra bean needed), and Spring's `LocalValidatorFactoryBean` wraps interpolation so the *default* interpolation call (used during normal `@Valid` binding) resolves against `LocaleContextHolder.getLocale()` — i.e. the same locale our `LocaleResolver` bean set for the request.

The practical effect: overriding a **standard Jakarta constraint's own message key** in the bundle localizes it for every annotated field, with no `message = "{...}"` needed on individual annotations:

```properties
# i18n/messages_ar.properties
jakarta.validation.constraints.NotBlank.message=هذا الحقل مطلوب ولا يجوز أن يكون فارغًا.
```

`i18n/messages.properties` / `i18n/messages_ar.properties` currently override: `NotBlank`, `NotNull`, `Email`, `Size`, `Past`, `Pattern`. Add more Jakarta constraint keys (`Max`, `Min`, `Digits`, `Future`, …) to both bundles as features start using them. A domain-specific validation message (not a generic constraint) should still use an explicit `message = "{some.specific.key}"` on the annotation, with `some.specific.key` defined in both bundles — e.g. the doctor availability cross-field rule uses `{doctor.availability.invalidRange}` on `@AssertTrue` (`AvailabilitySlotRequest.isValidRange()`).

> **List-bodied validation note.** Validation failures on a controller body that is a `List` (e.g. `@Valid List<@Valid AvailabilitySlotRequest>`) surface as `HandlerMethodValidationException`, not `MethodArgumentNotValidException`. `HealthCareExceptionHandler` handles both and returns the same `400` envelope with the (uninterpolated) constraint message keys in `errors`. 

## Domain-data translation (documented pattern, not yet implemented)

No feature package exists yet that owns translatable content (e.g. a doctor specialty name, a clinic name). When one does, use **locale-suffixed columns directly on the entity** — not a separate per-locale child table — since exactly two locales (`SupportedLocales.ALL` — `en`, `ar`) are supported and a join per translated field would be unjustified overhead for that fixed, small set:

- One column per translatable field per supported locale, on the same table as the entity: `name_en`, `name_ar` (and `description_en`, `description_ar`, …), added in the migration that creates the table.
- The default-locale column (`name_ar`, matching `SupportedLocales.DEFAULT`) is `NOT NULL`; other locale columns may be nullable until translated — a partially-translated row still has a usable value to fall back to, same as an unoverridden message-bundle key (§ above).
- No join, no `@EntityGraph`/`JOIN FETCH`, no child entity — the translated text loads with the aggregate root in a single query like any other column.
- The mapper builds a small `locale → value` map from the suffixed fields at request time and resolves it through a tiny lookup helper, so the fallback rule (missing locale → `SupportedLocales.DEFAULT`) stays identical across the app regardless of where the translated value came from. A shared `TranslationResolver` helper was originally extracted for this; it has since been retired (no feature has owned translatable domain data yet) and the lookup below is inline-by-design — re-introduce a shared helper only when a second feature needs the same logic:

  ```java
  SpecialtyResponse toResponse(Specialty specialty, Locale locale) {
      Map<String, String> translations = Map.of(
          SupportedLocales.ENGLISH.getLanguage(), specialty.getNameEn(),
          SupportedLocales.ARABIC.getLanguage(), specialty.getNameAr()
      );
      String name = translations.get(locale.getLanguage());
      if (name == null) {
          name = translations.get(SupportedLocales.DEFAULT.getLanguage());
      }
      if (name == null) {
          name = specialty.getNameEn();
      }

      return new SpecialtyResponse(
          Objects.requireNonNull(specialty.getId()),
          name
      );
  }
  ```

- The response DTO exposes only the resolved string for the request's locale (e.g. `SpecialtyResponse(id, name)`), never every locale column — consistent with CLAUDE.md §7 (a DTO exposes only what the consumer needs).
- Adding a locale later means adding its column(s) via a new Flyway migration (`ALTER TABLE ... ADD COLUMN name_<lang> ...`, backfilled or nullable per CLAUDE.md §5.3's zero-downtime rules) to every table that has suffixed columns — there's no single place that lists them, so grep for the existing locale's column name (e.g. `_en`) across `db/migration/` when adding a new language.

## Known limitations

- No end-to-end (`MockMvc`) test exercises `Accept-Language` through a real controller yet — there are no feature controllers to test against. Add one alongside the first real endpoint, asserting the header changes the response body's `message`/field content.
- No stored per-user language preference — locale is derived from the header on every request. Once `auth`/patient profiles exist, a preference could override the header, but that's an explicit future change to `LocalizationConfig`, not implemented speculatively today.
- Localized messages don't change the "no leakage to the client" rule — see [04-security.md](04-security.md#error-responses--no-leakage-to-the-client).
