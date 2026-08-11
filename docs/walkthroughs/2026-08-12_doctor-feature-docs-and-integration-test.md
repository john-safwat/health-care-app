# Doctor feature — integration tests, i18n keys, validation handlers, docs

**Date:** 2026-08-12

## Summary

The `doctor` feature (profiles, weekly availability, public search/browse) already existed in code but had **no integration tests and was still listed as "not yet built" in the docs**. This change closes both gaps:

- Added `DoctorFlowIntegrationTest` (10 end-to-end tests against Testcontainers Postgres) covering the self-only `DOCTOR`-gated profile/availability endpoints, the public search filters, pagination, on-leave exclusion, 401/403/404 behaviour, and the specialties reference data.
- While writing the tests, fixed two real bugs:
  - `DoctorMapper.toResponse` sorted the already-mapped `AvailabilitySlotResponse` stream with a `Comparator<DoctorAvailability>`, which failed to compile; sorting now happens on the entity stream **before** mapping.
  - Availability-range validation on a `List` body surfaced as `HandlerMethodValidationException` (not `MethodArgumentNotValidException`) and fell through to the catch-all → `500` instead of `400`. A dedicated handler now returns the standard `400` envelope.
- Added a `MethodArgumentTypeMismatchException` handler so a malformed search filter value (e.g. a non-UUID `specialtyId`) returns `400` instead of `500`.
- Added the missing message keys to `MessageKeys` and all three bundles (`messages.properties` / `_en` / `_ar`) for the doctor endpoints, the doctor/specialty `404`s, and the availability range rule.
- Brought the docs up to date: the doctor endpoints are now documented in `03-api-reference.md`, the `V3` doctor tables in `02-database-schema.md`, and `04-security.md` no longer claims "no role-based rules exist" — the doctor self-management `DOCTOR` gate is the first real `403` path.

## Files changed

### Production code
- `src/main/java/com/elevate/health_care/common/i18n/MessageKeys.java` — added `ERROR_DOCTOR_NOT_FOUND`, `ERROR_SPECIALTY_NOT_FOUND`, `DOCTOR_PROFILE_FETCHED`, `DOCTOR_PROFILE_UPDATED`, `DOCTOR_AVAILABILITY_FETCHED`, `DOCTOR_AVAILABILITY_UPDATED`, `DOCTOR_FOUND`, `DOCTOR_SEARCH_RESULTS`, `SPECIALTIES_FETCHED`, `DOCTOR_AVAILABILITY_INVALID_RANGE`.
- `src/main/resources/i18n/messages.properties` / `messages_en.properties` / `messages_ar.properties` — English and Arabic translations for the new keys.
- `src/main/java/com/elevate/health_care/common/exception_handler/HealthCareExceptionHandler.java` — added `@ExceptionHandler(MethodArgumentTypeMismatchException)` → `400`, and `@ExceptionHandler(HandlerMethodValidationException)` → `400` (list-bodied validation).
- `src/main/java/com/elevate/health_care/doctor/mapper/DoctorMapper.java` — sort `DoctorAvailability` entities before mapping to `AvailabilitySlotResponse` (fixes the type-mismatched comparator).

### Tests
- `src/test/java/com/elevate/health_care/doctor/DoctorFlowIntegrationTest.java` — new (10 tests, mirrors `PatientFlowIntegrationTest` conventions: `@Testcontainers` + `@ServiceConnection`, seeded `DOCTOR` users via `AuthRepository`, tokens via `/v1/auth/login`).

### Docs
- `docs/03-api-reference.md` — new "Doctor & specialty" section (all 7 endpoints + specialties), removed `doctor` from "Not yet built".
- `docs/02-database-schema.md` — `V3` migration row + `specialty`, `doctor`, `doctor_availability`, `doctor_specialty` tables.
- `docs/04-security.md` — new "Doctor profile — role-gated self-management, public professional read" section; corrected the "no role-based rules / 403 not triggerable" gap.
- `docs/05-localization.md` — business/domain message-key table; note on `HandlerMethodValidationException` for list bodies.

## API changes

- No endpoint shapes changed. Added docs for the existing `/v1/doctors*` and `/v1/specialties` endpoints (were previously undocumented/deferred).
- Behavioural fix: malformed query-param values now yield `400` (was `500`), and invalid availability ranges now yield `400` (was `500`).

## Schema changes

None — `V3__create_doctor_tables.sql` already shipped; it is now documented in `02-database-schema.md`.

## Security impact

- The `DOCTOR` role gate on `/v1/doctors/me*` is the first real-endpoint `403` path (service-thrown `AccessDeniedException` → handler). Documented in `04-security.md`.
- Search/browse (`/v1/doctors`, `/v1/doctors/{id}`) and `/v1/specialties` are public-read to any authenticated user by design.

## Configuration

None.

## Known limitations or follow-up tasks

- `DOCTOR` accounts can only be created directly in the database until the `admin` provisioning flow exists (noted in `03-api-reference.md`).
- No `Accept-Language` header is exercised by the new tests; the `05-localization.md` E2E note remains open.
