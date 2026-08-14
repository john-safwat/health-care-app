# 2026-08-15 — Flyway Schema Baseline & Hibernate Validation

## Summary
Introduced Flyway database migrations (`flyway-core` and `flyway-database-postgresql`) as the authoritative schema manager for the application per `CLAUDE.md` §5.1. Created `V1__baseline_existing_schema.sql` replicating the existing live database schema (`users`, `user_roles`, `patient_profiles`, `patient_profiles_allergies`, `patient_dependents`, `doctor_profiles`, `doctor_profiles_specialties`, `doctor_credentials`, `clinic_admin_profiles`, `admin_profiles`, `refresh_tokens`). Added `FlywayConfig` with explicit initialization ordering before `EntityManagerFactory`, flipped Hibernate `ddl-auto` from `update` to `validate` in both `dev` and `prod` profiles, and configured an in-memory H2 test configuration verifying schema compatibility across all test suites.

## Files changed

### Infrastructure / Dependencies / Config
- `pom.xml` — added `flyway-core`, `flyway-database-postgresql`, `h2` test dependency, set `java.version` to 17 matching the installed runtime.
- `src/main/resources/application.properties` — configured `spring.flyway.enabled=true`, `spring.flyway.baseline-on-migrate=true`, `spring.flyway.baseline-version=1`.
- `src/main/resources/application-dev.properties` — switched `spring.jpa.hibernate.ddl-auto=validate`.
- `src/main/resources/application-prod.properties` — switched `spring.jpa.hibernate.ddl-auto=validate`.
- `src/main/resources/db/migration/V1__baseline_existing_schema.sql` — baseline migration covering all 11 existing tables.
- `src/main/java/com/elevate/health_care/common/config/FlywayConfig.java` — explicit Flyway configuration and `BeanFactoryPostProcessor` dependency ordering.

### Entities
- `src/main/java/com/elevate/health_care/features/doctor/entity/DoctorProfile.java` — added explicit `@CollectionTable(name = "doctor_profiles_specialties")` and `@Column(name = "specialties")`.
- `src/main/java/com/elevate/health_care/features/patient/entity/PatientProfile.java` — added explicit `@CollectionTable(name = "patient_profiles_allergies")` and `@Column(name = "allergies")`.

### Tests
- `src/test/resources/application.properties` — test database configuration for in-memory H2 with Flyway migration execution and Hibernate schema validation.
- `src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker` — configured `mock-maker-subclass` for test runner stability in sandboxed environments.

### Documentation
- `docs/02-database-schema.md` — updated database schema documentation noting Flyway as authoritative.
- `docs/walkthroughs/2026-08-15_flyway-schema-baseline.md` — this walkthrough.
- `docs/walkthroughs/README.md` — added index entry for this walkthrough.

## API changes
None. This is an internal persistence and schema management refactoring.

## Schema changes
- `V1__baseline_existing_schema.sql`: Authoritative baseline reproducing the existing schema (`users`, `user_roles`, `patient_profiles`, `patient_profiles_allergies`, `patient_dependents`, `doctor_profiles`, `doctor_profiles_specialties`, `doctor_credentials`, `clinic_admin_profiles`, `admin_profiles`, `refresh_tokens`). Zero-downtime compatible with the existing database via Flyway's `baseline-on-migrate=true`.

## Security impact
None. Authentication, authorization, and token revocation tables remain functionally identical.

## Configuration
- `spring.flyway.enabled=true`
- `spring.flyway.baseline-on-migrate=true`
- `spring.flyway.baseline-version=1`
- `spring.jpa.hibernate.ddl-auto=validate`

## Known limitations or follow-up tasks
- Phase 1 will add `V2__create_clinic_tables.sql` for the clinic domain and doctor-clinic affiliations.
