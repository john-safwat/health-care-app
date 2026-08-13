# 2026-08-13 — Auth registration + login service layer (4 roles)

## Summary

Built the service-layer authentication for all four roles (`PATIENT`, `DOCTOR`, `CLINIC_ADMIN`, `ADMIN`): an `AuthService` with `login` and four `register*` methods, the supporting profile entities/repositories it needs to save, a localized `@SecurePassword` Bean-Validation constraint (complexity + HaveIBeenPwned compromise check), localized request/response DTOs, three domain exceptions wired into the existing `@RestControllerAdvice`, and the i18n wiring that makes `{key}` validation messages resolve per `Accept-Language`. **No controllers, no `SecurityFilterChain`, no JWT token-issuing in this pass** — those stay later. The task brief framed several profile entities as "already in place, do not modify"; in reality only a broken `PatientProfile` stub existed (no package, no Lombok, referencing undefined classes), so the project did not compile. Resolving that was part of this work.

## Files changed

### Entities created (so the project compiles and registers can save full profiles)
- `features/patient/entity/PatientProfile.java` — **relocated** from `features/auth/enitity/` (old broken stub deleted); package added, `@Getter @Setter`, id-based `equals`/`hashCode`, `@OneToOne(fetch = LAZY) @MapsId`.
- `features/patient/entity/InsurancePlan.java` — `@Embeddable`.
- `features/patient/entity/DependentRelationship.java` — enum.
- `features/patient/entity/Dependent.java` — `@Entity`, owns the `patient_id` FK.
- `features/doctor/entity/DoctorProfile.java` — `@MapsId` one-to-one with `AppUser`.
- `features/doctor/entity/Credential.java` — `@Entity`, owns `doctor_profile_id` FK.
- `features/admin/entity/ClinicAdminProfile.java` — clinic-scoped; `clinicId` nullable (future FK).
- `features/admin/entity/AdminProfile.java` — platform-wide.

### Repositories created
- `features/patient/repository/PatientProfileRepository.java`
- `features/doctor/repository/DoctorProfileRepository.java`
- `features/admin/repository/ClinicAdminProfileRepository.java`
- `features/admin/repository/AdminProfileRepository.java`

### Validation + config created
- `common/validation/SecurePassword.java` — `@Constraint(validatedBy = SecurePasswordValidator.class)`.
- `common/validation/SecurePasswordValidator.java` — complexity + HIBP via the existing `CompromisedPasswordChecker` bean (`HaveIBeenPwnedRestApiPasswordChecker`), fail-open driven by `app.password.pwned-check.fail-open`.
- `common/config/PasswordPolicyProperties.java` — `@ConfigurationProperties(prefix = "app.password.pwned-check")`.
- `common/config/ValidationConfig.java` — `WebMvcConfigurer.getValidator()` returns a `LocalValidatorFactoryBean` with `setValidationMessageSource(messageSource)` so `{key}` messages resolve per `Accept-Language` (Spring 7 API: the old `MessageSourceMessageInterpolator` no longer exists).

### Exceptions created
- `common/exception/InvalidCredentialsException.java` → 401 (`auth.invalidCredentials`).
- `common/exception/EmailAlreadyRegisteredException.java` → 409 (`auth.emailAlreadyRegistered`).
- `common/exception/PhoneAlreadyRegisteredException.java` → 409 (`auth.phoneAlreadyRegistered`).

### DTOs created (`features/auth/dto/`)
`LoginRequest`, `AuthResponse` (shared by login + all four registers; `LoginResponse` unified into it — TODO comment marks the future token field), `RegisterPatientRequest`, `RegisterDoctorRequest` (+ nested `CredentialInput`), `RegisterClinicAdminRequest`, `RegisterAdminRequest`.

### Service created
- `features/auth/service/AuthService.java` — `login` delegates to the existing `AuthenticationManager` and collapses both failure modes into `InvalidCredentialsException`; each `register*` is `@Transactional`, builds an `AppUser` with a single role, persists it, then persists the linked `@MapsId` profile; duplicate email/phone (DB unique constraint) rethrown as a typed 409. `registerClinicAdmin`/`registerAdmin` carry a code comment that they are not self-service — future controllers gate them behind `@PreAuthorize("hasRole('ADMIN')")`.

### Modified
- `common/i18n/SupportedLocales.java` — `DEFAULT = ENGLISH` (was `ARABIC`).
- `common/config/LocalizationConfig.java` — resolver default now English.
- `common/i18n/MessageKeys.java` — 10 new key constants.
- `src/main/resources/i18n/messages.properties` / `messages_en.properties` / `messages_ar.properties` — 10 new keys (validation.*, auth.*) with natural Arabic translations.
- `common/respose/BaseResponseBody.java` + new `common/respose/FieldError.java` — `Fail.errors` changed from `List<String>` to `List<FieldError>` (field → message).
- `common/exception_handler/HealthCareExceptionHandler.java` — 3 new `@ExceptionHandler`s (401/409/409); `handleValidationException` rewritten to emit `List<FieldError>` (field → localized message).
- `src/main/resources/application.properties` — `app.password.pwned-check.fail-open=true`.

## API changes

No endpoints added this pass (no controllers). `docs/03-api-reference.md` is still pending first-endpoint work. The DTOs/`AuthResponse` shapes documented here are the contract the future `AuthController` will expose.

## Schema changes

New tables: `patient_profiles`, `patient_dependents`, `doctor_profiles`, `doctor_credentials`, `clinic_admin_profiles`, `admin_profiles`, plus the `patient_profiles_allergies` / `doctor_profiles_specialties` element-collection tables. No Flyway migration (none exists yet — schema via `ddl-auto`); see [02-database-schema.md](../02-database-schema.md). Backward-compatible (additive only).

## Security impact

- New `@SecurePassword` policy enforced on every registration DTO password (min 10, upper/lower/digit/special, not in HIBP). Deliberately **not** on `LoginRequest.password` (a stored password may predate the policy).
- HIBP check fails open by config default (`app.password.pwned-check.fail-open=true`) so an HIBP outage does not block registration; set `false` to fail closed.
- `registerClinicAdmin` / `registerAdmin` are built but **not yet authorized** — the `@PreAuthorize("hasRole('ADMIN')")` gate is a controller-layer concern for the next pass. Until controllers exist, there is no public route to call them.
- `login` never reveals which side failed (single `InvalidCredentialsException` for "no such email" and "wrong password").

## Configuration

- New profile-agnostic default `app.password.pwned-check.fail-open=true` in `application.properties` (non-sensitive toggle — `CLAUDE.md` §4).
- Default locale changed from Arabic to English (`SupportedLocales.DEFAULT = ENGLISH`); Arabic still served via `Accept-Language: ar`.

## Known limitations / follow-up tasks

- No controllers / `SecurityFilterChain` changes / JWT token issuing yet — `AuthResponse` has a TODO token field.
- Duplicate email/phone disambiguation parses the Postgres constraint name from the cause chain (`users_email_key` / `users_phone_key`); Postgres-specific.
- `ClinicAdminProfile.clinicId` is a plain nullable UUID column pending a `clinics` table / FK.
- `CompromisedPasswordChecker`'s built-in HTTP client timeout is not configurable from our code, so the "~2s" target is best-effort — an accepted trade-off for reusing the existing bean instead of a second HIBP client.
- `InsurancePlan` / `Dependent` on `PatientProfile` are scaffolded (null at registration) until a profile-completion flow owns them.
- `JWTService`'s pre-existing `@Value` placeholder bug (`@Value("JWT_SECRET}")` etc.) remains out of scope.
- The pre-existing `HealthCareApplicationTests.contextLoads` (`@SpringBootTest`) requires the compose Postgres (Docker running) due to `ddl-auto`; the new tests are pure-Mockito / standalone-MockMvc and need no DB.