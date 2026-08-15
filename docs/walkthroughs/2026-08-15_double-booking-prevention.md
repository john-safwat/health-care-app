# Walkthrough: Double-Booking Prevention & Concurrency Guard

**Date**: 2026-08-15

## Summary
Fixed the check-then-act race condition in `ReservationServiceImpl.bookReservation` where two concurrent requests for the exact same slot could both pass application-level validation and create conflicting appointments. Added a database-enforced partial unique index on `(doctor_id, appointment_date, start_time)` for active reservation statuses (`PENDING_CONFIRMATION`, `CONFIRMED`), introduced `SlotAlreadyBookedException` mapped to HTTP 409 Conflict, caught database integrity violations on save/flush, and verified atomic concurrency behavior via an automated multi-threaded integration test against the real datasource.

---

## Files Changed

### Database & Migrations
- `src/main/resources/db/migration/common/` — Reorganized common baseline migrations V1–V9.
- `src/main/resources/db/migration/postgresql/V10__add_partial_unique_index_on_active_reservations.sql` — PostgreSQL partial unique index (`uk_reservations_doctor_slot_active`) on `reservations (doctor_id, appointment_date, start_time) WHERE status IN ('PENDING_CONFIRMATION', 'CONFIRMED')`.
- `src/main/resources/db/migration/h2/V10__add_partial_unique_index_on_active_reservations.sql` — H2 unique index for automated integration test environments.

### Core & Common
- `com.elevate.health_care.common.config.FlywayConfig` — Dynamic vendor resolution (`common` + DB vendor directory) ensuring migrations execute cleanly across PostgreSQL and H2.
- `com.elevate.health_care.common.exception.SlotAlreadyBookedException` — Domain exception representing slot booking conflicts.
- `com.elevate.health_care.common.i18n.MessageKeys` & `messages*.properties` — Added localized `error.slotAlreadyBooked` keys in English and Arabic.
- `com.elevate.health_care.common.exception_handler.HealthCareExceptionHandler` — Handled `SlotAlreadyBookedException` mapped to `HttpStatus.CONFLICT` (`409`).
- `com.elevate.health_care.features.doctor.entity.Credential` — Added `@Column(name = "\"year\"")` escaping reserved word.

### Reservation Domain
- `com.elevate.health_care.features.reservation.service.ReservationServiceImpl` — Replaced `IllegalStateException` with `SlotAlreadyBookedException`, wrapped `saveAndFlush` in `try-catch` catching `DataIntegrityViolationException`.

### Tests
- `com.elevate.health_care.features.reservation.service.ReservationServiceImplTest` — Updated unit tests for `SlotAlreadyBookedException` and `saveAndFlush`.
- `com.elevate.health_care.features.reservation.ReservationConcurrencyIntegrationTest` — Multi-threaded concurrent integration test firing simultaneous bookings for the same slot, asserting exactly 1 succeeds and 1 throws `SlotAlreadyBookedException`.

---

## Verification
- Clean test run: `./mvnw clean test` — 132 tests passing with 0 failures / 0 errors.
- Schema validated with Hibernate `ddl-auto=validate`.
