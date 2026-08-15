# 2026-08-15 — Reservations / Appointment Booking

## Summary
Implemented Phase 4 of the platform scope: introduced the `features/reservation/` vertical slice with `Reservation` aggregate root (patient, dependent, doctor, clinic, reservation type, status lifecycle, consultation price snapshot, notes, cancellation tracking). Added `V5__create_reservation_tables.sql` Flyway migration creating `reservations` table and composite slot index. Implemented `ReservationService` with concurrency/collision detection and IDOR protection for family dependents, integrated slot availability filtering in `AvailabilityService`, and added `PatientReservationController`, `DoctorReservationController`, and `ClinicReservationController` with role-based security.

## Files changed

### Database & Migrations
- `src/main/resources/db/migration/V5__create_reservation_tables.sql` — Flyway migration creating `reservations` table with foreign keys to `users`, `patient_dependents`, `clinics`, and composite index on `(doctor_id, appointment_date, start_time, status)`.

### Reservation Feature (`com.elevate.health_care.features.reservation`)
- `entity/ReservationStatus.java` — enum (`PENDING_CONFIRMATION`, `CONFIRMED`, `COMPLETED`, `CANCELLED`, `NO_SHOW`).
- `entity/ReservationType.java` — enum (`IN_PERSON`, `TELEMEDICINE`).
- `entity/Reservation.java` — `@Entity @Table(name = "reservations") extends BaseEntity` aggregate root.
- `dto/CreateReservationRequest.java`, `dto/ReservationResponse.java`, `dto/CancelReservationRequest.java`, `dto/UpdateReservationStatusRequest.java` — validation-annotated records.
- `mapper/ReservationMapper.java` — MapStruct mapper.
- `repository/ReservationRepository.java` — Spring Data JPA repository with active collision detection queries.
- `service/ReservationService.java`, `service/ReservationServiceImpl.java` — booking, double-booking prevention, cancellation, and role-based status updates.
- `controller/PatientReservationController.java` — `/v1/patients/me/reservations` for booking, history, and patient cancellation.
- `controller/DoctorReservationController.java` — `/v1/doctors/me/reservations` for doctor appointments and status transitions.
- `controller/ClinicReservationController.java` — `/v1/clinic-admins/me/clinic/reservations` for clinic admin appointment management.

### Availability Integration
- `features/availability/service/AvailabilityServiceImpl.java` — injected `ReservationRepository` to filter out booked reservation slots from bookable availability.

### Tests
- `src/test/java/com/elevate/health_care/features/reservation/service/ReservationServiceImplTest.java` — unit tests for booking, double-booking rejection, dependent verification, and cancellation.
- `src/test/java/com/elevate/health_care/features/reservation/controller/PatientReservationControllerTest.java` — MockMvc tests for patient reservations.
- `src/test/java/com/elevate/health_care/features/reservation/controller/DoctorReservationControllerTest.java` — MockMvc tests for doctor reservations.
- `src/test/java/com/elevate/health_care/features/reservation/controller/ClinicReservationControllerTest.java` — MockMvc tests for clinic reservations.
- `src/test/java/com/elevate/health_care/features/availability/service/AvailabilityServiceImplTest.java` — updated with `ReservationRepository` mock.

### Documentation
- `docs/02-database-schema.md` — documented `reservations` table and V5 migration.
- `docs/03-api-reference.md` — documented Reservation endpoints for patient, doctor, and clinic admin.
- `docs/04-security.md` — documented reservation authorization rules.
- `docs/walkthroughs/2026-08-15_reservations-and-booking.md` — this walkthrough.
- `docs/walkthroughs/README.md` — updated index.

## API changes

| Method | Effective Path | Role | Description |
|---|---|---|---|
| POST | `/api/v1/patients/me/reservations` | `PATIENT` | Book a consultation appointment |
| GET | `/api/v1/patients/me/reservations` | `PATIENT` | List patient's appointments |
| GET | `/api/v1/patients/me/reservations/{id}` | `PATIENT` | Get appointment details |
| POST | `/api/v1/patients/me/reservations/{id}/cancel` | `PATIENT` | Cancel appointment |
| GET | `/api/v1/doctors/me/reservations` | `DOCTOR` | List doctor's appointments (by date/status) |
| PATCH | `/api/v1/doctors/me/reservations/{id}/status` | `DOCTOR` | Update appointment status (confirm, complete, no-show, cancel) |
| GET | `/api/v1/clinic-admins/me/clinic/reservations` | `CLINIC_ADMIN` | List clinic appointments |
| PATCH | `/api/v1/clinic-admins/me/clinic/reservations/{id}/status` | `CLINIC_ADMIN` | Update clinic appointment status |

Updated `docs/03-api-reference.md`: Yes.

## Schema changes
- `V5__create_reservation_tables.sql`: Additive migration creating `reservations` table and index on `(doctor_id, appointment_date, start_time, status)`.

## Security impact
- Strict role isolation: `PATIENT` can only book for themselves or their verified dependents; `DOCTOR` can only review and transition their own appointments; `CLINIC_ADMIN` can only manage appointments at their assigned clinic.

## Configuration
None.

## Known limitations or follow-up tasks
- Phase 5: Event-driven notifications (appointment booked, confirmed, cancelled).
