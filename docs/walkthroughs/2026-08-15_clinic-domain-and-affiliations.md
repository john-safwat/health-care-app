# 2026-08-15 — Clinic Domain, Doctor Affiliations, and Clinic Admin Endpoints

## Summary
Implemented Phase 1 of the platform scope: introduced the `features/clinic/` vertical slice with `Clinic` aggregate root (address, facilities, photos, specialties, working hours, rating average, approval status, timezone) and `DoctorClinicAffiliation` invitation lifecycle (invited, active, removed). Created `ClinicAdminProfileService` and `ClinicAdminController` for clinic-admin self-service management and doctor roster invitations. Added doctor affiliation endpoints to `DoctorProfileController`. Added `V2__create_clinic_tables.sql` migration, MapStruct mappers, comprehensive service & controller unit/integration tests, and updated security and schema documentation.

## Files changed

### Database & Migrations
- `src/main/resources/db/migration/V2__create_clinic_tables.sql` — Flyway migration creating `clinics`, `clinic_facilities`, `clinic_photos`, `clinic_specialties`, `clinic_working_hours`, `doctor_clinic_affiliations`, and FK constraint on `clinic_admin_profiles.clinic_id`.

### Clinic Feature (`com.elevate.health_care.features.clinic`)
- `entity/Address.java` — `@Embeddable` with street, city, state, postalCode, country, lat, lng.
- `entity/WorkingHours.java` — `@Embeddable` with dayOfWeek, openTime, closeTime.
- `entity/ApprovalStatus.java` — enum (`PENDING`, `APPROVED`, `REJECTED`).
- `entity/AffiliationStatus.java` — enum (`INVITED`, `ACTIVE`, `REMOVED`).
- `entity/Clinic.java` — `@Entity @Table(name = "clinics") extends BaseEntity` aggregate root.
- `entity/DoctorClinicAffiliation.java` — `@Entity @Table(name = "doctor_clinic_affiliations")` join entity with unique constraint `(doctor_id, clinic_id)`.
- `dto/AddressDto.java`, `dto/WorkingHoursDto.java`, `dto/CreateClinicRequest.java`, `dto/UpdateClinicRequest.java`, `dto/ClinicResponse.java`, `dto/InviteDoctorRequest.java`, `dto/AffiliationResponseRequest.java`, `dto/DoctorAffiliationResponse.java` — validation-annotated records.
- `mapper/ClinicMapper.java` — MapStruct mapper for entities and DTOs.
- `repository/ClinicRepository.java`, `repository/DoctorClinicAffiliationRepository.java` — Spring Data JPA repositories.
- `service/ClinicService.java`, `service/ClinicServiceImpl.java` — clinic management and doctor invitation business logic.
- `controller/ClinicController.java` — public and admin endpoints under `/v1/clinics`.

### Admin Feature (`com.elevate.health_care.features.admin`)
- `dto/ClinicAdminProfileResponse.java`, `dto/ClinicAdminProfileUpdateRequest.java` — DTOs for clinic admin profile.
- `mapper/ClinicAdminProfileMapper.java` — MapStruct mapper for clinic admin profiles.
- `service/ClinicAdminProfileService.java`, `service/ClinicAdminProfileServiceImpl.java` — service managing clinic admin profile and assigned clinic lookup.
- `controller/ClinicAdminController.java` — `/v1/clinic-admins/me` and `/v1/clinic-admins/me/clinic/doctors/*` endpoints.

### Doctor Feature (`com.elevate.health_care.features.doctor`)
- `controller/DoctorProfileController.java` — added `GET /v1/doctors/me/affiliations` and `POST /v1/doctors/me/affiliations/{id}/respond`.

### Security Config (`com.elevate.health_care.common.config`)
- `SecurityConfig.java` — permitted public `GET /v1/clinics/*` and `GET /v1/clinics/*/doctors`.

### Tests
- `src/test/java/com/elevate/health_care/features/clinic/service/ClinicServiceImplTest.java` — unit tests for clinic creation, updates, and affiliation workflows.
- `src/test/java/com/elevate/health_care/features/clinic/controller/ClinicControllerTest.java` — controller tests for `/v1/clinics`.
- `src/test/java/com/elevate/health_care/features/admin/controller/ClinicAdminControllerTest.java` — controller tests for `/v1/clinic-admins`.

### Documentation
- `docs/02-database-schema.md` — documented `clinics`, collection tables, affiliations, and FK constraints.
- `docs/03-api-reference.md` — documented Clinic, ClinicAdmin, and Doctor affiliation endpoints.
- `docs/04-security.md` — documented role access rules.
- `docs/walkthroughs/2026-08-15_clinic-domain-and-affiliations.md` — this walkthrough.
- `docs/walkthroughs/README.md` — updated index.

## API changes

| Method | Effective Path | Role | Description |
|---|---|---|---|
| POST | `/api/v1/clinics` | `ADMIN` | Create new clinic |
| GET | `/api/v1/clinics/{id}` | Public | Get clinic details |
| PATCH | `/api/v1/clinics/{id}` | `CLINIC_ADMIN` | Update clinic profile (caller must be assigned to clinic) |
| GET | `/api/v1/clinics/{id}/doctors` | Public | List active doctors affiliated with clinic |
| GET | `/api/v1/clinic-admins/me` | `CLINIC_ADMIN` | Get current clinic admin profile |
| PATCH | `/api/v1/clinic-admins/me` | `CLINIC_ADMIN` | Update current clinic admin profile |
| POST | `/api/v1/clinic-admins/me/clinic/doctors/invite` | `CLINIC_ADMIN` | Invite registered doctor by email |
| DELETE | `/api/v1/clinic-admins/me/clinic/doctors/{doctorId}` | `CLINIC_ADMIN` | Remove doctor from clinic roster |
| GET | `/api/v1/doctors/me/affiliations` | `DOCTOR` | List clinic invitations and affiliations for doctor |
| POST | `/api/v1/doctors/me/affiliations/{id}/respond` | `DOCTOR` | Accept or reject clinic invitation |

Updated `docs/03-api-reference.md`: Yes.

## Schema changes
- `V2__create_clinic_tables.sql`: Backward-compatible additive migration creating 6 new tables (`clinics`, `clinic_facilities`, `clinic_photos`, `clinic_specialties`, `clinic_working_hours`, `doctor_clinic_affiliations`) and adding FK constraint `fk_clinic_admin_clinic` to `clinic_admin_profiles`.

## Security impact
- Added `CLINIC_ADMIN` role-gated endpoints for clinic admin profile and clinic roster management.
- `PATCH /api/v1/clinics/{id}` checks that the calling `CLINIC_ADMIN` is assigned to `id`, preventing unauthorized clinic modifications.
- Public read access permitted only for `GET /api/v1/clinics/{id}` and `GET /api/v1/clinics/{id}/doctors`.

## Configuration
None.

## Known limitations or follow-up tasks
- Phase 2: Specialty catalog decision & matching algorithm.
- Phase 3: Working hours to availability slot expansion and search filters (by location, specialty, date).
