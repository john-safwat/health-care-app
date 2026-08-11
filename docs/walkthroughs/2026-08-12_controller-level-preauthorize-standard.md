# Standardize role-based authorization on controller-level `@PreAuthorize`

**Date:** 2026-08-12

## Summary

Standardized the project's role-based authorization rule: **all simple role gates now live in `@PreAuthorize` on controller methods, never in the service layer.** This is the project-wide standard going forward for every feature (`clinic`, `appointment`, `review`, `notification`, `admin`, `telemedicine`, `payment`).

Concretely: the `doctor` self-management endpoints — `GET/PUT /v1/doctors/me` and `GET/PUT /v1/doctors/me/availability` — were previously role-gated in the service (`DoctorServiceImpl.requireDoctorUser()` throwing `AccessDeniedException`). They now carry `@PreAuthorize("hasRole('DOCTOR')")` on the controller, and the redundant service-side role check was removed. Because `@PreAuthorize` was not yet enabled anywhere, `@EnableMethodSecurity` was added to `SecurityConfig` (without it the annotations would be silently ignored and the 403 tests would fail).

The standard explicitly excludes contextual/relationship-based checks ("a doctor may view a patient's profile only if they share an appointment"): those belong in the service layer, where the owning entity can be loaded and checked — `@PreAuthorize` is for role gating only.

## Files changed

### Production code
- `src/main/java/com/elevate/health_care/common/config/SecurityConfig.java` — added `@EnableMethodSecurity` so `@PreAuthorize`/`@Secured`/`@RolesAllowed` are honored (`prePostEnabled` default).
- `src/main/java/com/elevate/health_care/doctor/controller/DoctorController.java` — added `@PreAuthorize("hasRole('DOCTOR')")` to `GET/PUT /v1/doctors/me` and `GET/PUT /v1/doctors/me/availability` (+ import).
- `src/main/java/com/elevate/health_care/doctor/service/DoctorServiceImpl.java` — removed `requireDoctorUser()`; `updateMyProfile` and `currentDoctorProfile` now use `currentUser()` directly (role gating is the controller's job); dropped the now-unused `UserRoles`/`AccessDeniedException` imports. The principal-scoped `findByUserId` lookup is unchanged.

### Tests
- `src/test/java/com/elevate/health_care/doctor/DoctorFlowIntegrationTest.java` — extended `doctorMeEndpoints_patientToken_returns403` to also assert `403` for `GET`/`PUT /v1/doctors/me/availability` with a non-`DOCTOR` (patient) token, confirming the refactor preserves the 403 behaviour on all four gated endpoints.

### Docs
- `docs/04-security.md` — new "Authorization standard — `@PreAuthorize` at the controller layer" section stating the standard explicitly and its boundary (role gating vs. contextual checks); the doctor-feature section now references the controller annotation instead of `requireDoctorUser()`; the error-response paragraph and known-gaps list updated accordingly.
- `docs/walkthroughs/2026-08-12_controller-level-preauthorize-standard.md` — this walkthrough.
- `docs/walkthroughs/README.md` — index entry.

## API changes

None — method, path, request/response shape, and status codes are unchanged. The 403 for non-`DOCTOR` callers is produced the same way (a failing authorization check surfaces as `AccessDeniedException` → `HealthCareExceptionHandler`'s `@ExceptionHandler(AccessDeniedException.class)` → 403 envelope). No `03-api-reference.md` change was needed (the required role per endpoint is unchanged).

## Schema changes

None.

## Security impact

- First real use of `@EnableMethodSecurity` + `@PreAuthorize` (`CLAUDE.md` §11's method-level security approach, previously anticipated but never wired).
- Role gate moved from service to controller: the `DOCTOR` rule for `/v1/doctors/me*` is now declared once, next to the endpoint definition. Enforced identically (verified by the extended 403 integration test).
- Documented project-wide standard: new role gates must be controller-level `@PreAuthorize`; contextual authorization stays in the service layer.

## Configuration

None — no `application*.yml`/env changes.

## Known limitations or follow-up tasks

- The `PATIENT` role gate for `/v1/patients/me` is still undecided (currently authenticated-only, non-`PATIENT` accounts 404 for lack of a profile row). Any future gate must follow this standard.
- `@EnableMethodSecurity` uses its defaults (`prePostEnabled=true`, `securedEnabled=false`, `jsr250Enabled=false`); only `@PreAuthorize` is used today.
