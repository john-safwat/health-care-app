# Convert all mappers to MapStruct

**Date:** 2026-08-12

## Summary

Adopted MapStruct **project-wide** (as `CLAUDE.md` §6 anticipates: "if MapStruct is introduced, do it project-wide, not for one feature only"). All four hand-written `@Component` mappers — `AuthMapper`, `PatientMapper`, `DoctorMapper`, `SpecialtyMapper` — became MapStruct `@Mapper` interfaces with `componentModel = "spring"`, so the generated implementations are Spring beans and the existing constructor-injected call sites (`AuthServiceImpl`, `PatientServiceImpl`, `DoctorServiceImpl`, `SpecialtyController`) are unchanged. Behaviour is preserved exactly, including the doctor response's sorted specialties/availability and the PUT-semantics `applyUpdate` (`onLeave` omitted → `false`).

## Files changed

### Production code
- `pom.xml` — added `mapstruct.version` property (`1.6.3`, latest stable; 1.7.x is still beta), the `org.mapstruct:mapstruct` runtime dependency, and `mapstruct-processor` to `annotationProcessorPaths` for both the `default-compile` and `default-testCompile` executions (after Lombok, so MapStruct sees Lombok-generated getters/setters).
- `src/main/java/com/elevate/health_care/auth/mapper/AuthMapper.java` — `@Mapper(componentModel = "spring")` interface; `toAuthResponse` maps `AppUser` + token pair → `AuthResponse` (`tokenType` constant `"Bearer"`, nested `AppUser` → `AuthUserResponse` via `toUserResponse`).
- `src/main/java/com/elevate/health_care/patient/mapper/PatientMapper.java` — MapStruct interface; `Patient` → `PatientResponse` with `userId`/`name`/`email`/`phone` sourced from the nested `AppUser`.
- `src/main/java/com/elevate/health_care/specialty/mapper/SpecialtyMapper.java` — MapStruct interface; `Specialty` → `SpecialtyResponse`. (Located in `specialty/` since the 2026-08-12 feature-package extraction — see [2026-08-12_specialty-feature-package.md](2026-08-12_specialty-feature-package.md); at the time of this change it sat under `doctor/mapper/`.)
- `src/main/java/com/elevate/health_care/doctor/mapper/DoctorMapper.java` — MapStruct interface; `toResponse`/`toSummary` map the account basics from the nested `AppUser` and use `default` methods (`mapSpecialties`, `mapAvailability`) to preserve the existing sort order (specialty name, then day-of-week + start time) that the hand-written mapper applied; `toAvailabilityEntity` ignores `id`/`doctor`; `applyUpdate` is a `@MappingTarget` update method with `onLeave` via expression `Boolean.TRUE.equals(request.onLeave())` (PUT full-replace semantics unchanged).

### Docs
- `docs/walkthroughs/2026-08-12_mapstruct-mappers.md` — this walkthrough.
- `docs/walkthroughs/README.md` — index entry.

## API changes

None — no endpoint, request, or response shape changed; the generated `*MapperImpl` output is byte-equivalent in behaviour to the hand-written classes.

## Schema changes

None.

## Security impact

None — no roles, permissions, or PHI-adjacent fields changed. (`AuthMapper` still maps the same identity fields; `DoctorResponse`/`PatientResponse` surface exactly the same fields as before.)

## Configuration

No `application*.yml`/env changes. New build-time dependency: `org.mapstruct:mapstruct` + `mapstruct-processor` (`pom.xml`).

## Known limitations or follow-up tasks

- MapStruct 1.6.3 is the latest stable release; 1.7.0 (beta) will bring Java 21 sequenced-collection and `ignore`-group support but was deliberately not adopted while in beta.
- The `docs/01-project-overview.md` vertical-slice description already covers the mappers as part of each feature package; no structural claim changed.
