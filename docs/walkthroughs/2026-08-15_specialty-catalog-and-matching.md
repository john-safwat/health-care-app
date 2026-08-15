# 2026-08-15 — Specialty Catalog & Localization

## Summary
Implemented Phase 2 of the platform scope: introduced the `features/specialty/` vertical slice with `Specialty` aggregate root (code, bilingual English and Arabic names and descriptions, icon URL, active state). Added `V3__create_specialty_tables.sql` Flyway migration seeding 10 standard medical specialties (Cardiology, Dermatology, Pediatrics, Orthopedics, Neurology, Ophthalmology, Dentistry, General Practice, Psychiatry, Gynecology). Implemented `SpecialtyService` with locale-aware retrieval based on `Accept-Language`, `SpecialtyController` with public discovery and Admin CRUD operations, comprehensive unit and MockMvc test coverage, and documentation updates.

## Files changed

### Database & Migrations
- `src/main/resources/db/migration/V3__create_specialty_tables.sql` — Flyway migration creating `specialties` table with unique constraint on `code` and seeding standard medical specialties.

### Specialty Feature (`com.elevate.health_care.features.specialty`)
- `entity/Specialty.java` — `@Entity @Table(name = "specialties") extends BaseEntity` aggregate root.
- `dto/CreateSpecialtyRequest.java`, `dto/UpdateSpecialtyRequest.java`, `dto/SpecialtyResponse.java`, `dto/SpecialtyDetailResponse.java` — validation-annotated records.
- `mapper/SpecialtyMapper.java` — MapStruct mapper with locale-aware transformation.
- `repository/SpecialtyRepository.java` — Spring Data JPA repository for specialty queries.
- `service/SpecialtyService.java`, `service/SpecialtyServiceImpl.java` — business logic for specialty management and localized queries.
- `controller/SpecialtyController.java` — public catalog and Admin CRUD endpoints under `/v1/specialties`.

### Security Config (`com.elevate.health_care.common.config`)
- `SecurityConfig.java` — permitted public `GET /v1/specialties` and `GET /v1/specialties/*`.

### Tests
- `src/test/java/com/elevate/health_care/features/specialty/service/SpecialtyServiceImplTest.java` — unit tests for locale resolution, code uniqueness, and CRUD logic.
- `src/test/java/com/elevate/health_care/features/specialty/controller/SpecialtyControllerTest.java` — controller tests for `/v1/specialties`.

### Documentation
- `docs/02-database-schema.md` — documented `specialties` table and V3 migration.
- `docs/03-api-reference.md` — documented Specialty endpoints.
- `docs/04-security.md` — documented Specialty public access and Admin role rules.
- `docs/walkthroughs/2026-08-15_specialty-catalog-and-matching.md` — this walkthrough.
- `docs/walkthroughs/README.md` — updated index.

## API changes

| Method | Effective Path | Role | Description |
|---|---|---|---|
| GET | `/api/v1/specialties` | Public | List active specialties (localized by `Accept-Language`) |
| GET | `/api/v1/specialties/{id}` | Public | Get specialty details (localized by `Accept-Language`) |
| POST | `/api/v1/specialties` | `ADMIN` | Create new medical specialty |
| PATCH | `/api/v1/specialties/{id}` | `ADMIN` | Update specialty details or active status |

Updated `docs/03-api-reference.md`: Yes.

## Schema changes
- `V3__create_specialty_tables.sql`: Additive migration creating `specialties` table with unique constraint on `code` and initial seed data.

## Security impact
- Public read access for `GET /api/v1/specialties` and `GET /api/v1/specialties/*`.
- Creation and modification endpoints restricted to platform `ADMIN` role.

## Configuration
None.

## Known limitations or follow-up tasks
- Phase 3: Doctor / Clinic availability slot generation & search filters linking doctor profiles and clinics by specialty.
