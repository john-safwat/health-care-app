# Specialty CRUD feature

**Date:** 2026-08-12

## Summary

Adds admin-managed CRUD for the `specialty` reference data that powers the
doctor-search filter. Before this change `specialty` was a fixed, read-only
master-data list (`GET /v1/specialties` backed directly by repository + mapper
in the controller). Now it is a managed resource: an `ADMIN` can create, rename,
and delete specialties through `POST/PUT/DELETE /v1/specialties`, while the list
stays public-read to any authenticated user. This is the first `ADMIN`-gated
endpoint surface in the project (previously the only role gate was
`DOCTOR` on the doctor self-management endpoints).

> **Follow-up (same day):** all `specialty` classes were later extracted from the
> `doctor/` package into their own top-level feature package
> `com.elevate.health_care.specialty` (see
> [2026-08-12_specialty-feature-package.md](2026-08-12_specialty-feature-package.md)).
> The paths below reflect the current (`specialty/`) location.

## Files changed

- `src/main/java/com/elevate/health_care/specialty/dto/request/SpecialtyRequest.java` — **new** request record (`@NotBlank @Size(max = 255) name`).
- `src/main/java/com/elevate/health_care/specialty/service/SpecialtyService.java` — **new** interface (`list` / `create` / `update` / `delete`).
- `src/main/java/com/elevate/health_care/specialty/service/SpecialtyServiceImpl.java` — **new** implementation.
- `src/main/java/com/elevate/health_care/specialty/mapper/SpecialtyMapper.java` — added MapStruct `toEntity(SpecialtyRequest)` and `applyUpdate(@MappingTarget, SpecialtyRequest)` (id + audit columns ignored).
- `src/main/java/com/elevate/health_care/specialty/controller/SpecialtyController.java` — now delegates to `SpecialtyService` (list no longer sorts in the controller); added `POST`, `PUT /{id}`, `DELETE /{id}`, all `@PreAuthorize("hasRole('ADMIN')")`.
- `src/main/java/com/elevate/health_care/common/i18n/MessageKeys.java` — added `SPECIALTY_CREATED`, `SPECIALTY_UPDATED`, `ERROR_SPECIALTY_ALREADY_EXISTS`, `ERROR_SPECIALTY_IN_USE`.
- `src/main/resources/i18n/messages.properties`, `messages_en.properties`, `messages_ar.properties` — the same four keys in all three bundles.
- `src/test/java/com/elevate/health_care/specialty/SpecialtyFlowIntegrationTest.java` — **new** Testcontainers test (10 cases, see below).
- `docs/03-api-reference.md`, `docs/04-security.md`, `docs/02-database-schema.md`, `docs/05-localization.md` — updated for the new endpoints/keys.

## API changes

- `POST /api/v1/specialties` — `ADMIN` only. `201 Created` + `Location` header, duplicate name → `409`.
- `PUT /api/v1/specialties/{id}` — `ADMIN` only. Rename, `200`; unknown id → `404`; name collision → `409`.
- `DELETE /api/v1/specialties/{id}` — `ADMIN` only. `204 No Content` (no body, per `CLAUDE.md` §8); unknown id → `404`; referenced by a doctor → `409`.
- `GET /api/v1/specialties` — unchanged behaviour (any authenticated user), but now served by the service (sorted by name).

Decisions worth flagging: name matching is **case-sensitive** (`Cardiology` ≠ `cardiology`), matching the Postgres `UNIQUE` constraint; a `DataIntegrityViolationException` on create/update/delete is translated to a typed `DuplicateResourceException` (`409`) using the same pre-check + flush-guard pattern as `AuthServiceImpl`; `DELETE` returns a bare `204` with no `BaseResponseBody` envelope per the `CLAUDE.md` §8 no-body rule.

## Schema changes

None. `specialty` keeps its single `name` column; the `description`/`Clinic` shapes that appear in the original plan docs were explicitly **not** implemented (out of scope). No new migration.

## Security impact

- First `ADMIN`-gated endpoints: `POST/PUT/DELETE /v1/specialties` carry controller-level `@PreAuthorize("hasRole('ADMIN')")` per the project-wide standard (role gates never live in the service). Non-`ADMIN` accounts get `403`; no token gets `401`.
- `GET /v1/specialties` stays open to any authenticated user (public-read reference data).
- No PHI/PII is involved; service logs only specialty ids.

## Configuration

No new configuration, environment variables, or secrets.

## Verification

`.\mvnw clean verify` → **BUILD SUCCESS**, 37 tests (10 new `SpecialtyFlowIntegrationTest` cases: create 201 + `Location`, duplicate name 409 + case-sensitivity, rename 200, rename-onto-existing 409, unknown-id 404 for PUT and DELETE, delete 204 + removed from list, delete-referenced 409, patient-token 403, no-token 401).

## Known limitations or follow-up tasks

- A specialty in use by a doctor cannot be deleted until that doctor unlinks it (`PUT /v1/doctors/me` with the specialty removed) — there is no force/unlink endpoint yet.
- No pagination on `GET /v1/specialties` (reference-data list, small fixed scale — acceptable under `CLAUDE.md` §16's "reference data" carve-out).
- The first `ADMIN` account still requires admin-provisioning (no self-service path exists).
