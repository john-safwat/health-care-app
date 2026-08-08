# 2026-08-08 — Convert all Kotlin sources to Java; remove the Kotlin toolchain

## Summary

Kotlin is gone. The seven Kotlin source files in `common/` and the one Kotlin test file are rewritten as Java or deleted, the `kotlin-maven-plugin` and its compiler plugins are stripped from `pom.xml`, and the project's `docs/01-project-overview.md` "Java / Kotlin coexistence" section is removed. The conversion also exposes (and fixes) a latent pom configuration problem: the `maven-compiler-plugin` had a duplicate `compile` execution with no `<annotationProcessorPaths>` that was silently overriding the default execution, so Lombok had never actually been running on any Java file in the project — even though it was wired into the pom and CLAUDE.md §5.2 / §18 expect it as the standard entity shape. With the duplicate removed, Lombok is now generating getters, setters, the protected no-arg constructor on `BaseEntity`, the `log` field on `HealthCareExceptionHandler`, and the constructor on the same class.

The Kotlin→Java choice is irreversible-but-reversible in the same way any large rename is: re-introducing Kotlin would mean re-adding the toolchain, re-converting the new `.java` files, and re-doing all the cross-references. There was no commitment to Kotlin in CLAUDE.md (CLAUDE.md is Java/Lombok-centric throughout — every Kotlin mention there was an anti-rule about Lombok), and the recent friction around the `BaseEntity.kt` Lombok-on-Kotlin problem made it clear the project doesn't want to maintain both.

## Files changed

### `common/audit/`

- **`AuditorAwareImpl.kt`** *(deleted)* — 12-line Kotlin `@Component` returning `Optional.of("System User")`.
- **`AuditorAwareImpl.java`** *(new)* — byte-equivalent Java class. No fields, no Lombok needed beyond what Spring's `@Component` already gives.

### `common/i18n/`

- **`SupportedLocales.kt`** *(deleted)* — Kotlin `object` (singleton) with 4 `val Locale` / `List<Locale>` fields.
- **`MessageKeys.kt`** *(deleted)* — Kotlin `object` with 4 `const val String` constants.
- **`SupportedLocales.java`** *(new)* — `public final class` with `private` constructor + `public static final` fields. Public surface (`ENGLISH`, `ARABIC`, `DEFAULT`, `ALL`) identical.
- **`MessageKeys.java`** *(new)* — `public final class` with `private` constructor + `public static final String` fields. Identical public surface.

### `common/base/`

- **`BaseEntity.kt`** *(deleted)* — Kotlin `abstract class` with `@MappedSuperclass` and four auditing `var` fields.
- **`BaseEntity.java`** *(new)* — `public abstract class` with the same `@MappedSuperclass` and four `private` fields. Uses Lombok per `CLAUDE.md` §5.2: `@Getter @Setter @NoArgsConstructor(access = AccessLevel.PROTECTED)`. The protected no-arg constructor is what Hibernate needs to instantiate the concrete subclass via reflection.

### `common/respose/`

- **`ResponseUtils.kt`** *(deleted)* — Kotlin `sealed class ResponseUtils<T>` with nested `data class Success<T>` / `data class Fail<T>`, a `companion object` for `success(...)` / `fail(...)` factories, and a `toResponseEntity()` method.
- **`ResponseBody.java`** *(new)* — `public sealed interface ResponseBody<T> permits ResponseBody.Success, ResponseBody.Fail` with two nested `record` subtypes. `@JsonInclude(NON_NULL)` is on the interface (inherited by the records). `Success<T>(int code, HttpStatus status, String message, T data)` and `Fail<T>(int code, HttpStatus status, String message, List<String> errors)` are simple record-carriers.
- **`ResponseUtils.java`** *(new)* — non-instantiable `public final class` exposing only the three static factories: `success(T data, String message, HttpStatus status)`, `fail(HttpStatus status, String message, List<String> errors)`, and `toResponseEntity(ResponseBody<T> body)`. Signatures are byte-identical to the previous Kotlin call sites in `HealthCareExceptionHandler` so no controller code needs to change.

### `common/exception_handler/`

- **`HealthCareExceptionHandler.kt`** *(deleted)* — Kotlin `@RestControllerAdvice` with four `@ExceptionHandler` methods taking a `WebRequest` and `Locale`. Constructor-injected `MessageSource`. Used Kotlin `?: defaultMessage` (elvis) in a `messageFor` helper. Used top-level `private val log = LoggerFactory.getLogger(...)` since Lombok `@Slf4j` doesn't process Kotlin.
- **`HealthCareExceptionHandler.java`** *(new)* — Java `@RestControllerAdvice` with `@RequiredArgsConstructor` on the `final MessageSource messageSource` field (Lombok generates the constructor) and `@Slf4j` (Lombok generates the `log` field). The four `@ExceptionHandler` methods have identical signatures; the `?: defaultMessage` elvis collapses to a plain `messageSource.getMessage(...)` call because that method already returns the `defaultMessage` (never null) on a missing key.

### `common/config/`

- **`LocalizationConfig.kt`** *(deleted)* — 24-line Kotlin `@Configuration` with one `@Bean` returning `AcceptHeaderLocaleResolver`.
- **`LocalizationConfig.java`** *(new)* — byte-equivalent Java class.

### `src/test/java/com/elevate/health_care/common/exception_handler/`

- **`HealthCareExceptionHandlerTest.kt`** *(deleted)* — the only test for any of the seven converted files. Per user decision (see "Open questions" in the plan): delete the file entirely rather than convert it. The exception handler logic is implicitly covered by the Java `MockMvc` end-to-end test that will land alongside the first feature endpoint — this was already a follow-up in the [2026-08-08 i18n walkthrough](2026-08-08_i18n-localization-foundation.md). Removing the test here also surfaces a previously-hidden fact: the project currently has **zero** Java test coverage of any behaviour. The pre-existing `HealthCareApplicationTests.contextLoads()` only verifies the Spring context loads; it asserts nothing about the codebase.

### `pom.xml`

- **Removed `<kotlin.version>2.3.10</kotlin.version>`** property (dead config after the rest of the cleanup).
- **Removed `kotlin-stdlib-jdk8`** dependency.
- **Removed `kotlin-test`** dependency.
- **Removed the entire `kotlin-maven-plugin` block** including:
  - the `<executions>` for `compile` and `test-compile` (which were re-compiling `src/main/java` / `src/test/java` for Kotlin),
  - the embedded `kotlin-maven-noarg` + `kotlin-maven-allopen` plugin dependencies,
  - the `<configuration>` block with `<jvmTarget>1.8</jvmTarget>`, the `jpa` / `all-open` / `spring` compiler plugins, and the six `<option>all-open:annotation=...</option>` lines for `javax.persistence` and `jakarta.persistence` Entity / Embeddable / MappedSuperclass.
- **Removed a duplicate pair of `<execution>` blocks** in `maven-compiler-plugin` (the `compile` and `testCompile` IDs with no `<annotationProcessorPaths>`). These were left over from the mixed Java/Kotlin build setup — they were binding the same `compile` / `test-compile` phases as the default executions but with empty configurations, so Maven was using them and silently dropping the Lombok annotation processor. With the duplicate removed, Lombok's `@Getter` / `@Setter` / `@NoArgsConstructor` / `@Slf4j` / `@RequiredArgsConstructor` annotations now actually generate code.
- **Lombok dependency left as-is** — it was already declared (`org.projectlombok:lombok` with `<optional>true</optional>`, version inherited from `spring-boot-starter-parent` 4.1.0) and is now wired correctly into `maven-compiler-plugin` via `<annotationProcessorPaths>`.

### `docs/`

- **`docs/01-project-overview.md`**:
  - Removed the "Java / Kotlin coexistence" section entirely.
  - Updated the "Dependencies added" bullet: `kotlin-stdlib-jdk8 + kotlin-maven-plugin` → `org.projectlombok:lombok` (annotation processor).
  - Updated every `.kt` file reference to `.java` (`AuditorAwareImpl.kt` → `.java`, `BaseEntity.kt` → `.java`, `HealthCareExceptionHandler.kt` → `.java`).
  - Updated the response-envelope tree entry: `ResponseUtils (sealed Success/Fail)` → `ResponseBody (sealed Success/Fail records) + ResponseUtils (static factories)`.
  - Added a note about the `common/respose/` typo (out of scope for this PR, tracked as a follow-up).
- **`docs/04-security.md`** — `.kt` → `.java` path references; `ResponseUtils.Fail` → `ResponseBody.Fail` (the envelope rename).
- **`docs/05-localization.md`** — `.kt` → `.java` path references.
- **`docs/walkthroughs/2026-08-08_jpa-auditing-base-entity.md`**:
  - Updated the Summary to describe the Java `BaseEntity.java` (was `BaseEntity.kt`).
  - Updated "Files changed" to describe the new `BaseEntity.java` using Lombok; removed the "No Lombok here — Lombok does not process Kotlin sources" paragraph; added a note that the original Kotlin version is now superseded.
  - Updated known limitations: `Instant?` / `String?` Kotlin nullability → `Instant` / `String` Java types; "Kotlin will report …" → IDE generic "the IDE will report …".
- **`docs/walkthroughs/2026-08-08_i18n-localization-foundation.md`** — file path references updated to `.java`; the deleted-test entries annotated as deleted.
- **`docs/walkthroughs/2026-08-07_error-response-envelope.md`**:
  - Updated the `ResponseUtils.kt` entry to describe the Java `sealed interface ResponseBody<T> permits Success, Fail` with `record` subtypes; added a note that the conversion preserves the closed-hierarchy intent.
  - Updated the `HealthCareExceptionHandler` entry to reflect the Java + Lombok-`@Slf4j` shape.
  - Updated the package-typo follow-up to reference `.java` files.
  - Removed the "Logging uses `org.slf4j.LoggerFactory` directly … because Lombok does not process Kotlin sources" line — now obsolete.

## API changes

None at the call-site level. Every public surface (`AuditorAwareImpl`'s bean name `"auditorAwareImpl"`, `SupportedLocales.ENGLISH`/`.ARABIC`/`.DEFAULT`/`.ALL`, `MessageKeys.ERROR_*`, `BaseEntity` column names, `ResponseUtils.success(...)`/`.fail(...)`/`.toResponseEntity(...)`, `HealthCareExceptionHandler`'s `@ExceptionHandler` mappings, `LocalizationConfig.localeResolver()`) is byte-identical to the pre-conversion Kotlin version. `docs/03-api-reference.md` still doesn't exist (no endpoints yet).

> **Follow-up (2026-08-08, same day):** hand-written builders were added to `ResponseBody.Success` / `ResponseBody.Fail` as an alternative construction path — `ResponseBody.Success.<T>builder()...build()` / `ResponseBody.Fail.<T>builder()...build()`. See [2026-08-08_response-body-builders.md](2026-08-08_response-body-builders.md). Additive, not a breaking change: the static factories on `ResponseUtils` are still the primary public API; the builders are an option for callers that prefer incremental fluent construction.

## Schema changes

None. `BaseEntity` still carries the same four columns with the same names (`CREATED_AT`, `CREATED_BY`, `UPDATED_AT`, `UPDATED_BY`).

## Security impact

None. The PHI / "no leakage to the client" rules in `docs/04-security.md` still hold. The exception handler's behaviour is unchanged.

## Configuration

- `pom.xml`: Kotlin toolchain removed (property, two dependencies, the entire `kotlin-maven-plugin` block, and the duplicate `maven-compiler-plugin` executions). Lombok is now actually wired up.
- No `application.yml` / `application-<profile>.yml` changes.
- No `.env.example` changes.

## Known limitations / follow-up tasks

- **`common/respose/` package typo is preserved.** Renaming the package to `common/response/` touches every call site in the codebase (currently just `HealthCareExceptionHandler.java` + `ResponseUtils.java` + `ResponseBody.java` + their tests-to-be). Tracked here as the canonical follow-up — was already a known follow-up in the [2026-08-07 error-envelope walkthrough](2026-08-07_error-response-envelope.md).
- **`HealthCareExceptionHandlerTest` was deleted, not converted.** Re-add a Java `MockMvc` test for the exception handler alongside the first feature endpoint — this was already a follow-up in the [2026-08-08 i18n walkthrough](2026-08-08_i18n-localization-foundation.md). Until then, the project has zero Java test coverage of any behaviour.
- **`spring-boot-starter-aspectj` is still in the pom** even though the AOP `UpdateAuditAspect` was removed in commit `7f9cbe3`. It is a candidate for removal; not done here.
- **Lombok 1.18.46 emits a `sun.misc.Unsafe::objectFieldOffset` deprecation warning** at compile time. This is from Lombok's own internal reflection (`lombok.permit.Permit`) and is harmless on Java 26. Track upstream; do not disable the warning.
- **CLAUDE.md itself was not edited.** Its §18 "Lombok does not process Kotlin sources" rule was already implicit in the Java-first doctrine; the rule's wording is not stated as a CLAUDE.md rule that needed deleting, just a one-line `docs/01-project-overview.md` note that has been removed. CLAUDE.md's 5 Lombok mentions (§5.2, §6, §7, §12, §18) all remain valid and are now load-bearing rather than partially-inert.
- **IDE will report `BaseEntity` and its four fields as "never used"** until an `@Entity` subclasses it. This is expected for a `@MappedSuperclass`; do not delete the class on the basis of the warning. (Same caveat as in the original [2026-08-08 BaseEntity walkthrough](2026-08-08_jpa-auditing-base-entity.md).)
- **The pom now contains the correct, minimal Lombok + Java config.** Any future contributor who wants to add a `.kt` file will need to re-add the Kotlin toolchain — the door is not closed (no `enforcer` rules prohibit it), but the friction is real and the project direction is now clear.
