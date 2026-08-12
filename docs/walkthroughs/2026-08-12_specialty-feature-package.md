# Specialty feature package extraction

**Date:** 2026-08-12

## Summary

Extracted the `specialty` reference-data code out of the `doctor` feature into
its own top-level feature package, `com.elevate.health_care.specialty`, so every
feature in the layout sits at the same level under `com.elevate.health_care`
(`auth`, `common`, `doctor`, `patient`, `specialty`) as required by
`CLAUDE.md` §1. This is a **pure package move** — no behaviour, endpoint, or
schema change; every specialty class was relocated with `git mv` (history
preserved) and only package declarations, imports, and docs were touched.

Before: the specialty classes lived under `doctor/` (`doctor.dto.request.SpecialtyRequest`,
`doctor.entity.Specialty`, `doctor.mapper.SpecialtyMapper`, `doctor.repository.SpecialtyRepository`,
`doctor.service.SpecialtyService`/`SpecialtyServiceImpl`, `doctor.controller.SpecialtyController`),
even though the endpoints they back are `/v1/specialties*` and the feature
semantics are independent of `doctor`.

## Files changed

Moved (all via `git mv`, `doctor/` → `specialty/`):

- `src/main/java/com/elevate/health_care/doctor/controller/SpecialtyController.java` → `com/elevate/health_care/specialty/controller/SpecialtyController.java`
- `src/main/java/com/elevate/health_care/doctor/dto/request/SpecialtyRequest.java` → `com/elevate/health_care/specialty/dto/request/SpecialtyRequest.java`
- `src/main/java/com/elevate/health_care/doctor/dto/response/SpecialtyResponse.java` → `com/elevate/health_care/specialty/dto/response/SpecialtyResponse.java`
- `src/main/java/com/elevate/health_care/doctor/entity/Specialty.java` → `com/elevate/health_care/specialty/entity/Specialty.java`
- `src/main/java/com/elevate/health_care/doctor/mapper/SpecialtyMapper.java` → `com/elevate/health_care/specialty/mapper/SpecialtyMapper.java`
- `src/main/java/com/elevate/health_care/doctor/repository/SpecialtyRepository.java` → `com/elevate/health_care/specialty/repository/SpecialtyRepository.java`
- `src/main/java/com/elevate/health_care/doctor/service/SpecialtyService.java` → `com/elevate/health_care/specialty/service/SpecialtyService.java`
- `src/main/java/com/elevate/health_care/doctor/service/SpecialtyServiceImpl.java` → `com/elevate/health_care/specialty/service/SpecialtyServiceImpl.java`
- `src/test/java/com/elevate/health_care/doctor/SpecialtyFlowIntegrationTest.java` → `com/elevate/health_care/specialty/SpecialtyFlowIntegrationTest.java` (package + `SpecialtyRepository` import updated)

Import references updated in the `doctor` feature (still resolve to the same
classes, now cross-package):

- `src/main/java/com/elevate/health_care/doctor/entity/Doctor.java` — added `import com.elevate.health_care.specialty.entity.Specialty;` (the `@ManyToMany specialties` association previously resolved within the same package).
- `src/main/java/com/elevate/health_care/doctor/service/DoctorServiceImpl.java` — `Specialty`/`SpecialtyRepository` imports repointed to `specialty.entity` / `specialty.repository`.
- `src/main/java/com/elevate/health_care/doctor/mapper/DoctorMapper.java` — `Specialty`/`SpecialtyResponse` imports repointed to `specialty.entity` / `specialty.dto.response`.
- `src/main/java/com/elevate/health_care/doctor/dto/response/DoctorResponse.java` / `DoctorSummaryResponse.java` — added `import com.elevate.health_care.specialty.dto.response.SpecialtyResponse;` (previously same-package).

Docs:

- `docs/01-project-overview.md` — `doctor/` marked as built; `specialty/` documented as its own feature package; `appointment`, `medical_record` still unbuilt.
- `docs/03-api-reference.md` — "Doctor & specialty" intro now names the `specialty/` feature package.
- `docs/04-security.md` — noted `SpecialtyServiceImpl` lives in `specialty/`.
- `docs/02-database-schema.md` — `specialty` entity path updated to `specialty.entity.Specialty`.
- `docs/walkthroughs/2026-08-12_specialty-crud-feature.md` — file paths updated to the `specialty/` location, with a cross-link note.
- `docs/walkthroughs/README.md` — index entry added for this walkthrough.

## API changes

None. `/v1/specialties*` endpoints, their request/response shapes, roles, and
status codes are unchanged. `docs/03-api-reference.md` still covers them under
"Doctor & specialty".

## Schema changes

None. No new Flyway migration; the `specialty` table (and the `doctor_specialty`
join table) are untouched.

## Security impact

None. The `ADMIN`-gate on `POST/PUT/DELETE /v1/specialties` and the public-read
`GET /v1/specialties` are unchanged; only the package of the classes carrying
the annotations changed.

## Configuration

No new configuration, environment variables, or secrets.

## Verification

`.\mvnw clean verify` → **BUILD SUCCESS**, 37 tests (the 10
`SpecialtyFlowIntegrationTest` cases now run from `com.elevate.health_care.specialty`).

## Known limitations or follow-up tasks

- `Doctor` (a `doctor`-feature entity) still holds a `@ManyToMany Set<Specialty>`
  association and `DoctorServiceImpl`/`DoctorMapper` reach into `specialty`'s
  repository/entity directly. Under the strict `CLAUDE.md` §1 rule — "a feature
  package may depend on another feature only through its public interface
  (service interface + DTOs), never another feature's `Repository`/`Entity`" —
  this is a cross-feature entity/repository dependency. It predates this move
  (the two were one feature before), and it is kept because the `doctor_specialty`
  join is a genuine relational link. Whether to refactor `Doctor` to depend on
  `Specialty` only via `SpecialtyService` + ids (e.g. a query-side join or a
  specialty reference DTO) is tracked as an open decision.
