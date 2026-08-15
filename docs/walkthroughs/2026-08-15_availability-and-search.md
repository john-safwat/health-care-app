# 2026-08-15 — Doctor Schedules, Availability Slots, and Multi-Criteria Search

## Summary
Implemented Phase 3 of the platform scope: introduced the `features/availability/` vertical slice with `DoctorSchedule` (recurring weekly working hours) and `DoctorScheduleOverride` (vacations/exceptions and custom time windows). Implemented `AvailabilityService` for dynamic slot slicing and exception handling, `SearchService` for multi-criteria filtering of doctors and clinics (by specialty, city, price range, keyword, availability date), and `DoctorScheduleController`, `AvailabilityController`, and `SearchController`. Added `V4__create_availability_tables.sql` Flyway migration, comprehensive unit & MockMvc test suites, and documentation updates.

## Files changed

### Database & Migrations
- `src/main/resources/db/migration/V4__create_availability_tables.sql` — Flyway migration creating `doctor_schedules` and `doctor_schedule_overrides` tables.

### Availability & Search Feature (`com.elevate.health_care.features.availability`)
- `entity/DoctorSchedule.java` — `@Entity @Table(name = "doctor_schedules") extends BaseEntity` aggregate.
- `entity/DoctorScheduleOverride.java` — `@Entity @Table(name = "doctor_schedule_overrides")` exception entity.
- `dto/CreateScheduleRequest.java`, `dto/ScheduleResponse.java` — recurring schedule DTOs.
- `dto/CreateScheduleOverrideRequest.java`, `dto/ScheduleOverrideResponse.java` — single-date exception DTOs.
- `dto/AvailableSlotDto.java` — time slot DTO with start/end time, date, and doctor/clinic IDs.
- `dto/DoctorSearchCriteria.java`, `dto/DoctorSearchResult.java` — multi-criteria doctor search models.
- `dto/ClinicSearchCriteria.java`, `dto/ClinicSearchResult.java` — multi-criteria clinic search models.
- `repository/DoctorScheduleRepository.java`, `repository/DoctorScheduleOverrideRepository.java` — Spring Data JPA repositories.
- `mapper/ScheduleMapper.java` — MapStruct mapper for schedule entities and DTOs.
- `service/DoctorScheduleService.java`, `service/DoctorScheduleServiceImpl.java` — doctor schedule and override CRUD.
- `service/AvailabilityService.java`, `service/AvailabilityServiceImpl.java` — slot slicing algorithm with override priority.
- `service/SearchService.java`, `service/SearchServiceImpl.java` — multi-criteria search filtering for doctors and clinics.
- `controller/DoctorScheduleController.java` — doctor self-service schedule endpoints under `/v1/doctors/me/schedules`.
- `controller/AvailabilityController.java` — public availability slot calculation under `/v1/availability/doctors/{doctorId}`.
- `controller/SearchController.java` — public multi-criteria search under `/v1/search/doctors` and `/v1/search/clinics`.

### Clinic Feature Updates
- `features/clinic/repository/ClinicRepository.java` — added `findByApprovalStatus(ApprovalStatus)` query method.

### Security Config (`com.elevate.health_care.common.config`)
- `SecurityConfig.java` — permitted public `GET /v1/availability/**` and `GET /v1/search/**`.

### Tests
- `src/test/java/com/elevate/health_care/features/availability/service/AvailabilityServiceImplTest.java` — slot generation, day-off overrides, and custom hour window tests.
- `src/test/java/com/elevate/health_care/features/availability/service/DoctorScheduleServiceImplTest.java` — schedule validation and ownership tests.
- `src/test/java/com/elevate/health_care/features/availability/controller/DoctorScheduleControllerTest.java` — doctor schedule controller tests.
- `src/test/java/com/elevate/health_care/features/availability/controller/AvailabilityControllerTest.java` — availability controller tests.
- `src/test/java/com/elevate/health_care/features/availability/controller/SearchControllerTest.java` — doctor and clinic search tests.

### Documentation
- `docs/02-database-schema.md` — documented `doctor_schedules` and `doctor_schedule_overrides` tables and V4 migration.
- `docs/03-api-reference.md` — documented schedule, availability, and search endpoints.
- `docs/04-security.md` — documented public vs `DOCTOR` role access rules.
- `docs/walkthroughs/2026-08-15_availability-and-search.md` — this walkthrough.
- `docs/walkthroughs/README.md` — updated index.

## API changes

| Method | Effective Path | Role | Description |
|---|---|---|---|
| GET | `/api/v1/doctors/me/schedules` | `DOCTOR` | List recurring weekly schedules |
| POST | `/api/v1/doctors/me/schedules` | `DOCTOR` | Create recurring weekly schedule |
| DELETE | `/api/v1/doctors/me/schedules/{id}` | `DOCTOR` | Delete recurring schedule |
| GET | `/api/v1/doctors/me/schedules/overrides` | `DOCTOR` | List schedule exceptions/overrides |
| POST | `/api/v1/doctors/me/schedules/overrides` | `DOCTOR` | Create single-date schedule override/day off |
| DELETE | `/api/v1/doctors/me/schedules/overrides/{id}` | `DOCTOR` | Delete schedule override |
| GET | `/api/v1/availability/doctors/{doctorId}` | Public | Calculate bookable slots on date/clinic |
| GET | `/api/v1/search/doctors` | Public | Multi-criteria search for doctors |
| GET | `/api/v1/search/clinics` | Public | Multi-criteria search for clinics |

Updated `docs/03-api-reference.md`: Yes.

## Schema changes
- `V4__create_availability_tables.sql`: Additive migration creating `doctor_schedules` and `doctor_schedule_overrides` tables with foreign keys to `users` and `clinics`.

## Security impact
- Public read access permitted for `GET /api/v1/availability/**` and `GET /api/v1/search/**`.
- Schedule management endpoints restricted to `DOCTOR` role.

## Configuration
None.

## Known limitations or follow-up tasks
- Phase 4: Reservations / Appointment booking reserving slots calculated by `AvailabilityService`.
