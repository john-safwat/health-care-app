# 2026-08-13 — MapStruct mappers + controller/service package reorganization

## Summary

Follow-up refactor to the same day's role-profile-controllers work, requested directly: (1) convert the three hand-written `Entity <-> DTO` mapper classes (`PatientProfileMapper`, `DoctorProfileMapper`, `AdminProfileMapper`) to MapStruct `@Mapper(componentModel = "spring")` interfaces, and (2) move each feature's `Controller`/`Service`/`ServiceImpl` out of the top-level feature package into `controller/`/`service/` subfolders, matching the layout `features/auth/service/` already used. Both changes are internal reorganization — no behavior, endpoint, or schema change.

## Files changed

### `pom.xml`
- Added `mapstruct.version` (1.6.3) and `lombok-mapstruct-binding.version` (0.2.0) properties.
- Added `org.mapstruct:mapstruct` dependency.
- Added `org.projectlombok:lombok-mapstruct-binding` and `org.mapstruct:mapstruct-processor` to `maven-compiler-plugin`'s `annotationProcessorPaths`, in both the `default-compile` and `default-testCompile` executions, **after** `lombok` in the list — order matters: Lombok must generate getters/setters before MapStruct's processor reads them, and `lombok-mapstruct-binding` is the artifact that makes that ordering work for javac's tool-independent annotation processing.

### Mappers converted (hand-written `@Component` class → `@Mapper(componentModel = "spring")` interface)
- `features/patient/mapper/PatientProfileMapper.java` — `toResponse`/`applyUpdate` (`@Mapping(target = "user.name" etc.)`, `id`/`user`/`dependents` explicitly `ignore = true` on `applyUpdate` so nothing intended to stay untouched trips MapStruct's "unmapped target property" warning), `toDependentResponse`/`toDependentResponseList` (the list method carries `@IterableMapping(nullValueMappingStrategy = RETURN_DEFAULT)` so a null `dependents` collection still maps to an empty list, matching the old hand-written behavior), `toDependentEntity`/`applyDependentUpdate`, `toInsuranceResponse`/`toInsurancePlan`.
- `features/doctor/mapper/DoctorProfileMapper.java` — same shape for `DoctorProfile`/`Credential`.
- `features/admin/mapper/AdminProfileMapper.java` — same shape for `AdminProfile` (no nested collection).

`nullValueMappingStrategy` is a `@IterableMapping`/`@BeanMapping` attribute, not a `@Mapping` attribute — an earlier attempt to put it directly on `@Mapping(target = "dependents", ...)` failed to compile (`cannot find symbol: method nullValueMappingStrategy()`); moving the null-default behavior onto a dedicated `List<Dependent> -> List<DependentResponse>` mapping method fixed it.

### Package reorganization (`git mv`, package declaration + imports updated)
- `features/patient/PatientProfileController.java` → `features/patient/controller/PatientProfileController.java`
- `features/patient/PatientProfileService.java` → `features/patient/service/PatientProfileService.java`
- `features/patient/PatientProfileServiceImpl.java` → `features/patient/service/PatientProfileServiceImpl.java`
- `features/doctor/DoctorProfileController.java` → `features/doctor/controller/DoctorProfileController.java`
- `features/doctor/DoctorProfileService.java` → `features/doctor/service/DoctorProfileService.java`
- `features/doctor/DoctorProfileServiceImpl.java` → `features/doctor/service/DoctorProfileServiceImpl.java`
- `features/admin/AdminProfileController.java` → `features/admin/controller/AdminProfileController.java`
- `features/admin/AdminProfileService.java` → `features/admin/service/AdminProfileService.java`
- `features/admin/AdminProfileServiceImpl.java` → `features/admin/service/AdminProfileServiceImpl.java`

Each feature package now looks like `features/auth/`'s existing shape: `controller/`, `service/`, `mapper/`, `dto/`, `entity/`, `repository/` subfolders, no classes left at the feature package's top level. Controllers gained an explicit `import ...service.XProfileService;` (previously same-package, no import needed); service interfaces gained an import of their controller purely for the existing `{@link XController}` javadoc cross-reference (now a different package).

## API changes

None — same 12 endpoints, same request/response shapes, same roles. `docs/03-api-reference.md` unchanged.

## Schema changes

None.

## Security impact

None — `@PreAuthorize` placement, aggregate-scoped dependent/credential lookups, and the admin `permissionsLevel` exclusion are all unchanged; only file location and mapper implementation mechanism moved.

## Configuration

None.

## Known limitations or follow-up tasks

- `features/auth/` still has no `controller/` subfolder since it has no controller yet — nothing to move there.
- MapStruct-generated `*MapperImpl` classes live under `target/generated-sources/annotations` (standard Maven annotation-processor output, gitignored) — not committed, regenerated on every build.
- Verified via `./mvnw clean verify -Dtest='!HealthCareApplicationTests'`: 15/15 tests pass, zero compiler warnings (the earlier MapStruct "unmapped target properties" warnings were resolved with explicit `ignore = true` mappings, per CLAUDE.md §17 — no new warnings). `HealthCareApplicationTests.contextLoads` remains excluded for the same pre-existing, environment-only reason documented in the previous walkthrough.
