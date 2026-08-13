# 2026-08-13 — Role-profile controllers (patient/doctor/admin) + AuthService DIP fix

## Summary

Two changes. First, fixed a Dependency Inversion violation: `AuthService` was the only service class in the codebase and was concrete, with no interface for callers to depend on — it's now an interface (`AuthService`) plus its sole implementation (`AuthServiceImpl`). Second, built the first real HTTP surface for three of the four role-profile features: `PatientProfileController`, `DoctorProfileController`, and `AdminProfileController`, each following the full Controller → Service (interface) → ServiceImpl → Mapper → Repository stack from CLAUDE.md §6, self-service only (`GET`/`PATCH /api/v1/{resource}/me`, driven off the authenticated principal, never a path/query id). Patient gained dependent CRUD and doctor gained credential CRUD as dedicated sub-resource endpoints, both scoped inside the caller's own aggregate root (no separate repository for `Dependent`/`Credential`, so there's no id to reach across users with). `ClinicAdminProfile`, an `AuthController`, and admin-viewing-other-users endpoints are explicitly out of scope for this pass.

`@EnableMethodSecurity` did not exist anywhere in the codebase — added to `SecurityConfig` so the new `@PreAuthorize` annotations are actually enforced rather than silently ignored.

## Files changed

### `features/auth/service/` (DIP fix)
- `AuthService.java` — **rewritten** from a concrete `@Service` class to an interface (`login`, `registerPatient`, `registerDoctor`, `registerClinicAdmin`, `registerAdmin`).
- `AuthServiceImpl.java` — **new**, `@Service implements AuthService`, method bodies moved over unchanged from the old `AuthService.java`.

### `common/` (shared infra for the new controllers)
- `exception/EntityNotFoundException.java` — **new**; thrown by every `/me`/sub-resource `findById` lookup.
- `exception_handler/HealthCareExceptionHandler.java` — new `@ExceptionHandler(EntityNotFoundException.class)` → 404.
- `i18n/MessageKeys.java` — new `ERROR_ENTITY_NOT_FOUND` constant.
- `config/SecurityConfig.java` — added `@EnableMethodSecurity`.

### `features/patient/` (new)
- `entity/PatientProfile.java` — added `addDependent`/`removeDependent` helpers to keep the bidirectional `Dependent.patient` link in sync (CLAUDE.md §5.2; the entity previously only had a bulk `setDependents`).
- `dto/PatientProfileResponse.java`, `PatientProfileUpdateRequest.java`, `InsuranceResponse.java`, `InsuranceRequest.java`, `DependentResponse.java`, `DependentRequest.java`.
- `mapper/PatientProfileMapper.java`.
- `PatientProfileService.java` (interface) + `PatientProfileServiceImpl.java`.
- `PatientProfileController.java` — `GET`/`PATCH /me`, `POST`/`PATCH`/`DELETE /me/dependents/{dependentId}`.

### `features/doctor/` (new)
- `entity/DoctorProfile.java` — added `addCredential`/`removeCredential` helpers (same rationale as patient's dependents).
- `dto/DoctorProfileResponse.java`, `DoctorProfileUpdateRequest.java`, `CredentialResponse.java`, `CredentialRequest.java`.
- `mapper/DoctorProfileMapper.java`.
- `DoctorProfileService.java` (interface) + `DoctorProfileServiceImpl.java`.
- `DoctorProfileController.java` — `GET`/`PATCH /me`, `POST /me/credentials`, `DELETE /me/credentials/{credentialId}`.

### `features/admin/` (new)
- `dto/AdminProfileResponse.java`, `AdminProfileUpdateRequest.java` (department only — see Security impact).
- `mapper/AdminProfileMapper.java`.
- `AdminProfileService.java` (interface) + `AdminProfileServiceImpl.java`.
- `AdminProfileController.java` — `GET`/`PATCH /me`.

### Tests
- `src/test/java/.../auth/service/AuthServiceTest.java` — `@InjectMocks` field type changed from `AuthService` to `AuthServiceImpl` (Mockito needs a concrete type to instantiate). No assertion logic changed; all 9 cases still pass.

## API changes

6 new endpoints (patient) + 4 new (doctor) + 2 new (admin) — full method/path/request/response/role reference in [03-api-reference.md](../03-api-reference.md) (new file, first endpoint work). `docs/03-api-reference.md` was created as part of this task.

## Schema changes

None. No new entity, no new column, no Flyway migration — only two new instance methods on existing entities (`addDependent`/`removeDependent`, `addCredential`/`removeCredential`).

## Security impact

- **DIP**: `AuthService` interface + `AuthServiceImpl` — no behavior change, but callers (and tests) now depend on the abstraction.
- **`@EnableMethodSecurity`** added to `SecurityConfig` — previously absent, so any `@PreAuthorize` anywhere in the codebase would have been silently unenforced.
- Every new controller method is gated by a class-level `@PreAuthorize("hasRole('PATIENT'|'DOCTOR'|'ADMIN')")` and resolves the acting user's id from `@AuthenticationPrincipal AppUser`, never from a path/query parameter — a caller cannot address another user's profile.
- Dependent/credential sub-resource endpoints look up the target only inside the caller's own loaded aggregate (`profile.getDependents()`/`profile.getCredentials()`), so an id belonging to a different patient/doctor resolves to 404, not another user's data (no IDOR).
- `AdminProfileUpdateRequest` deliberately excludes `permissionsLevel` — a self-service permission-level edit would be a privilege-escalation path.
- New `EntityNotFoundException` → 404 (`error.entityNotFound`), added to both `messages.properties` and `messages_ar.properties`.

## Configuration

None — no new `application.yml`/`application.properties` keys, no new environment variables.

## Known limitations or follow-up tasks

- No `AuthController` — these new endpoints have no way to be reached with a real issued JWT yet (tracked pre-existing gap in [04-security.md](../04-security.md)).
- `ClinicAdminProfile` still has no controller/DTOs (user request scoped this pass to admin/doctor/patient only).
- No admin endpoint to browse/manage other users' profiles — a platform-console feature, deliberately out of scope.
- No public "browse doctors" endpoint (e.g. for booking) — belongs to a future `appointment` feature.
- The pre-existing `HealthCareApplicationTests.contextLoads` (`@SpringBootTest`) still requires the compose Postgres; verified this failure pre-dates this change (reproduces identically on a clean checkout) and is unrelated — all new/modified unit tests (`AuthServiceTest`, `AuthMessageLocaleTest`, `SecurePasswordValidatorTest`) pass.
