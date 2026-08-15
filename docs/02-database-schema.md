# Database Schema

PostgreSQL, reached via `spring.datasource.url=${DATABASE_URL}` in both `dev` and `prod` (see `.env` / `.env.example`). `compose.yaml` defines a local Postgres container for optional local-only use, but Spring Boot's Docker Compose support is disabled (`spring.docker.compose.enabled=false`) in both profiles so the app always connects to whatever `DATABASE_URL` points at — the shared server DB by default — instead of auto-starting and binding to a local container.

**Flyway is authoritative on the classpath** (per `CLAUDE.md` §5): schema versioning is managed via SQL migrations under `src/main/resources/db/migration/`. Hibernate's `ddl-auto` is set to `validate` in both `dev` and `prod` profiles. `V1__baseline_existing_schema.sql` captures the baseline schema of existing tables with `spring.flyway.baseline-on-migrate=true` configured for zero-downtime adoption against existing databases.

## Tables

### `users` — account aggregate root
Entity: `features/auth/enitity/AppUser.java` (extends `BaseEntity`).

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | `@GeneratedValue(strategy = UUID)` |
| `email` | varchar, **unique** | login identifier (`UserDetails.getUsername()` returns it) |
| `password` | varchar | BCrypt hash |
| `name` | varchar | display name |
| `phone` | varchar, **unique** | E.164-ish |
| `CREATED_AT` / `UPDATED_AT` / `CREATED_BY` / `UPDATED_BY` | timestamptz / varchar | from `BaseEntity` |

### `user_roles` — role collection
`@ElementCollection` on `AppUser.roles`, `@Enumerated(EnumType.STRING)`.

| column | type | notes |
| --- | --- | --- |
| `user_id` | uuid FK → `users.id` | join column |
| `role` | varchar not null | `PATIENT` / `DOCTOR` / `CLINIC_ADMIN` / `ADMIN` |

### `patient_profiles` — patient aggregate (one-to-one with `users`)
Entity: `features/patient/entity/PatientProfile.java`. PK shared with `users` via `@MapsId` (`user_id` is both FK and PK).

| column | type | notes |
| --- | --- | --- |
| `id` (= `user_id`) | uuid PK / FK → `users.id` | `@MapsId` |
| `dob` | date | `LocalDate` (date-of-birth, not an instant) |
| `allergies` | collection table `patient_profiles_allergies` (varchar) | `@ElementCollection` |
| `providerName`, `policyNumber`, `groupNumber`, `validUntil` | varchar / date | `@Embedded InsurancePlan` (scaffolded; null at registration) |

### `patient_dependents` — dependents under a patient
Entity: `features/patient/entity/Dependent.java`. `@OneToMany(mappedBy = "patient")` from `PatientProfile`.

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `patient_id` | uuid FK → `patient_profiles.id` | owning side |
| `name` | varchar | |
| `dob` | date | |
| `relationship` | varchar | `DependentRelationship` enum as string (`SPOUSE`/`CHILD`/`PARENT`/`SIBLING`/`OTHER`) |

### `doctor_profiles` — doctor aggregate (one-to-one with `users`)
Entity: `features/doctor/entity/DoctorProfile.java`. PK shared via `@MapsId`.

| column | type | notes |
| --- | --- | --- |
| `id` (= `user_id`) | uuid PK / FK → `users.id` | `@MapsId` |
| `bio` | text (`@Lob`) | |
| `pricePerVisit` | numeric | `BigDecimal` |
| `specialties` | collection table `doctor_profiles_specialties` (varchar) | `@ElementCollection`; see `V11__repair_baseline_missing_tables.sql` note below — this table was found missing on a baselined environment despite being declared in `V1` |

### `doctor_credentials` — credentials under a doctor
Entity: `features/doctor/entity/Credential.java`. `@OneToMany(mappedBy = "doctor")` from `DoctorProfile`.

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `doctor_profile_id` | uuid FK → `doctor_profiles.id` | owning side |
| `title`, `issuer`, `year` | varchar / integer | |

### `clinic_admin_profiles` — clinic-scoped admin (one-to-one with `users`)
Entity: `features/admin/entity/ClinicAdminProfile.java`. PK shared via `@MapsId`.

| column | type | notes |
| --- | --- | --- |
| `id` (= `user_id`) | uuid PK / FK → `users.id` | `@MapsId` |
| `permissionsLevel` | varchar | |
| `clinicId` | uuid FK → `clinics.id` | references `clinics.id` (`ON DELETE SET NULL`) |

### `admin_profiles` — platform-wide admin (one-to-one with `users`)
Entity: `features/admin/entity/AdminProfile.java`. PK shared via `@MapsId`.

| column | type | notes |
| --- | --- | --- |
| `id` (= `user_id`) | uuid PK / FK → `users.id` | `@MapsId` |
| `department` | varchar | |
| `permissionsLevel` | varchar | |

### `clinics` — clinic aggregate root
Entity: `features/clinic/entity/Clinic.java` (extends `BaseEntity`).

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | `@GeneratedValue(strategy = UUID)` |
| `name` | varchar not null | display name |
| `street`, `city`, `state`, `postal_code`, `country`, `lat`, `lng` | varchar / numeric | `@Embedded Address` |
| `phone` | varchar | contact phone |
| `rating_avg` | numeric(3,2) not null | default `0.0` |
| `approval_status` | varchar(20) not null | `PENDING`, `APPROVED`, `REJECTED` |
| `timezone` | varchar(100) not null | default `UTC` (e.g. `Africa/Cairo`) |
| `created_at`, `created_by`, `updated_at`, `updated_by` | timestamptz / varchar | from `BaseEntity` |

### `clinic_facilities`, `clinic_photos`, `clinic_specialties`, `clinic_working_hours`
Collection tables for `Clinic`.
- `clinic_facilities`: `clinic_id` (FK), `facility` (varchar)
- `clinic_photos`: `clinic_id` (FK), `photo_url` (varchar)
- `clinic_specialties`: `clinic_id` (FK), `specialties` (varchar)
- `clinic_working_hours`: `clinic_id` (FK), `day_of_week` (varchar), `open_time` (time), `close_time` (time)

### `doctor_clinic_affiliations` — doctor roster in clinic
Entity: `features/clinic/entity/DoctorClinicAffiliation.java`.

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `doctor_id` | uuid FK → `users.id` | doctor account id |
| `clinic_id` | uuid FK → `clinics.id` | clinic aggregate id |
| `status` | varchar(20) not null | `INVITED`, `ACTIVE`, `REMOVED` |
| `invited_at` | timestamptz not null | invitation timestamp |
| `responded_at` | timestamptz | acceptance / rejection timestamp |

Unique constraint: `(doctor_id, clinic_id)`.

### `specialties` — medical specialty catalog
Entity: `features/specialty/entity/Specialty.java` (extends `BaseEntity`).

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | `@GeneratedValue(strategy = UUID)` |
| `code` | varchar(50) unique not null | canonical code (e.g. `CARDIOLOGY`, `DERMATOLOGY`) |
| `name_en` | varchar(100) not null | English display name |
| `name_ar` | varchar(100) not null | Arabic display name |
| `description_en` | text | English description |
| `description_ar` | text | Arabic description |
| `icon_url` | varchar(500) | SVG/PNG icon URL |
| `is_active` | boolean not null | default `true` |
| `created_at`, `created_by`, `updated_at`, `updated_by` | timestamptz / varchar | from `BaseEntity` |

### `doctor_schedules` — doctor recurring weekly working hours
Entity: `features/availability/entity/DoctorSchedule.java` (extends `BaseEntity`).

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `doctor_id` | uuid FK → `users.id` | doctor account id |
| `clinic_id` | uuid FK → `clinics.id` | nullable (for independent/telemedicine schedule) |
| `day_of_week` | varchar(20) not null | `MONDAY`, `TUESDAY`, etc. |
| `start_time` | time not null | e.g. `09:00:00` |
| `end_time` | time not null | e.g. `17:00:00` |
| `slot_duration_minutes` | integer not null | default `30` |
| `is_active` | boolean not null | default `true` |
| `created_at`, `created_by`, `updated_at`, `updated_by` | timestamptz / varchar | from `BaseEntity` |

### `doctor_schedule_overrides` — doctor single-date exceptions / day-off overrides
Entity: `features/availability/entity/DoctorScheduleOverride.java`.

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `doctor_id` | uuid FK → `users.id` | doctor account id |
| `clinic_id` | uuid FK → `clinics.id` | nullable |
| `override_date` | date not null | specific exception date (e.g. `2026-08-20`) |
| `is_unavailable` | boolean not null | `true` marks day off / vacation |
| `custom_start_time` | time | custom working window start |
| `custom_end_time` | time | custom working window end |
| `reason` | varchar(255) | notes/reason |
| `created_at`, `created_by` | timestamptz / varchar | audit |

### `reservations` — patient appointment reservations
Entity: `features/reservation/entity/Reservation.java` (extends `BaseEntity`).

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `patient_id` | uuid FK → `users.id` | patient account id |
| `dependent_id` | uuid FK → `patient_dependents.id` | nullable (when booking for family dependent) |
| `doctor_id` | uuid FK → `users.id` | doctor account id |
| `clinic_id` | uuid FK → `clinics.id` | nullable (for telemedicine) |
| `reservation_type` | varchar(20) not null | `IN_PERSON`, `TELEMEDICINE` |
| `status` | varchar(30) not null | `PENDING_CONFIRMATION`, `CONFIRMED`, `COMPLETED`, `CANCELLED`, `NO_SHOW` |
| `appointment_date` | date not null | appointment date |
| `start_time` | time not null | slot start time |
| `end_time` | time not null | slot end time |
| `price` | numeric(10,2) not null | consultation price snapshot |
| `notes` | text | patient symptoms / notes |
| `cancellation_reason` | varchar(500) | reason when cancelled |
| `cancelled_by` | varchar(50) | user ID / actor who cancelled |
| `created_at`, `created_by`, `updated_at`, `updated_by` | timestamptz / varchar | from `BaseEntity` |

Index: `idx_reservations_doctor_slot` on `(doctor_id, appointment_date, start_time, status)`.

### `notifications` — user in-app notifications
Entity: `features/notification/entity/Notification.java` (extends `BaseEntity`).

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `recipient_id` | uuid FK → `users.id` | recipient account id |
| `title` | varchar(200) not null | notification headline |
| `message` | text not null | notification body |
| `notification_type` | varchar(50) not null | `APPOINTMENT_BOOKED`, `APPOINTMENT_CONFIRMED`, `APPOINTMENT_CANCELLED`, `APPOINTMENT_COMPLETED`, `CLINIC_INVITATION`, `GENERAL` |
| `reference_id` | uuid | related entity UUID (e.g. reservation id) |
| `is_read` | boolean not null, default `false` | read status |
| `read_at` | timestamptz | timestamp when opened/read |
| `created_at`, `created_by`, `updated_at`, `updated_by` | timestamptz / varchar | from `BaseEntity` |

Index: `idx_notifications_recipient_unread` on `(recipient_id, is_read, created_at DESC)`.

### `reviews` — verified patient consultation reviews & ratings
Entity: `features/review/entity/Review.java` (extends `BaseEntity`).

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `reservation_id` | uuid FK → `reservations.id`, unique | ensures 1 review per completed appointment |
| `patient_id` | uuid FK → `users.id` | reviewer patient id |
| `doctor_id` | uuid FK → `users.id` | reviewed doctor id |
| `clinic_id` | uuid FK → `clinics.id` | reviewed clinic id (nullable) |
| `rating` | integer not null (1..5) | 1 to 5 stars |
| `comment` | text | patient feedback text |
| `is_anonymous` | boolean not null, default `false` | hides patient identity publicly |
| `created_at`, `created_by`, `updated_at`, `updated_by` | timestamptz / varchar | from `BaseEntity` |

Indexes: `idx_reviews_doctor` on `(doctor_id, rating, created_at DESC)`, `idx_reviews_clinic` on `(clinic_id, rating, created_at DESC)`.

### `telemedicine_sessions` — video consultation rooms
Entity: `features/telemedicine/entity/TelemedicineSession.java` (extends `BaseEntity`).

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `reservation_id` | uuid FK → `reservations.id`, unique | 1:1 with telemedicine reservation |
| `doctor_id` | uuid FK → `users.id` | doctor account id |
| `patient_id` | uuid FK → `users.id` | patient account id |
| `room_id` | varchar(100) unique not null | video consultation room identifier |
| `session_status` | varchar(30) not null | `SCHEDULED`, `ACTIVE`, `ENDED` |
| `started_at` | timestamptz | start timestamp |
| `ended_at` | timestamptz | end timestamp |
| `created_at`, `created_by`, `updated_at`, `updated_by` | timestamptz / varchar | from `BaseEntity` |

Indexes: `idx_telemed_patient` on `(patient_id, session_status)`, `idx_telemed_doctor` on `(doctor_id, session_status)`.

### `telemedicine_messages` — consultation in-room chat messages
Entity: `features/telemedicine/entity/TelemedicineMessage.java`.

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `session_id` | uuid FK → `telemedicine_sessions.id` | session reference |
| `sender_id` | uuid FK → `users.id` | sender account id |
| `content` | text not null | message content |
| `attachment_url` | varchar(500) | optional file/image attachment |
| `sent_at` | timestamptz not null | send timestamp |
| `is_read` | boolean not null, default `false` | read receipt |

Index: `idx_telemed_messages_session` on `(session_id, sent_at ASC)`.

### `payments` — consultation reservation payments & transactions
Entity: `features/payment/entity/Payment.java` (extends `BaseEntity`).

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `reservation_id` | uuid FK → `reservations.id`, unique | 1:1 with reservation |
| `patient_id` | uuid FK → `users.id` | paying patient account id |
| `amount` | numeric(10, 2) not null | payment amount |
| `currency` | varchar(10) not null, default `'EGP'` | currency code |
| `payment_method` | varchar(50) not null | `CREDIT_CARD`, `WALLET`, `CASH`, `FAWRY` |
| `payment_status` | varchar(30) not null | `PENDING`, `COMPLETED`, `FAILED`, `REFUNDED` |
| `transaction_reference` | varchar(100) unique not null | gateway transaction reference ID |
| `refund_reason` | varchar(500) | refund notes / reason |
| `created_at`, `created_by`, `updated_at`, `updated_by` | timestamptz / varchar | from `BaseEntity` |

Indexes: `idx_payments_patient` on `(patient_id, payment_status)`, `idx_payments_status` on `(payment_status, created_at DESC)`.

### `refresh_tokens` — issued-refresh-token revocation store
Entity: `features/auth/enitity/RefreshToken.java`. `@ManyToOne` (unidirectional — no back-reference collection on `AppUser`) to `users`.

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | generated |
| `user_id` | uuid FK → `users.id`, not null | |
| `token_hash` | varchar(64), **unique**, not null | SHA-256 + Base64 of the JWT refresh token string — the raw token is never stored (same rationale as password hashing) |
| `expires_at` | timestamptz, not null | copied from the JWT's own `exp` claim at issuance, for a future cleanup job — not itself re-checked at validation time (the JWT's own signature+expiry check is authoritative there) |
| `revoked` | boolean, not null, default `false` | set `true` on rotation (`/refresh`), explicit `/logout`, or left `false` until then |
| `created_at` | timestamptz, not null | `@CreationTimestamp` |

One row is inserted every time a token pair is minted (login, any `register*`, or a successful `/refresh`); rotating a refresh token flips the presented row's `revoked` to `true` rather than deleting it (so reuse of an already-rotated token can be detected and rejected — see `AuthServiceImpl.refreshToken`). No scheduled cleanup job exists yet — rows accumulate indefinitely; purging expired/revoked rows is a known follow-up.

### `password_reset_otps` — short-lived password reset OTP & reset token storage
Entity: `features/auth/enitity/PasswordResetOtp.java`. `@ManyToOne` (unidirectional) to `users`.
Migrations: `V12__create_password_reset_otp_table.sql`, `V13__add_reset_token_to_password_reset_otps.sql`.

| column | type | notes |
| --- | --- | --- |
| `id` | uuid PK | `@GeneratedValue(strategy = UUID)` |
| `user_id` | uuid FK → `users.id`, not null | references `users.id` (`ON DELETE CASCADE`) |
| `otp_hash` | varchar(64), not null | SHA-256 + Base64 of the 6-digit numeric OTP (raw OTP is never stored or logged) |
| `expires_at` | timestamptz, not null | 10-minute expiry |
| `used` | boolean, not null, default `false` | flipped to `true` upon successful OTP verification or expiration / lockout |
| `attempt_count` | integer, not null, default `0` | tracks verification attempts (capped at 5 before lockout) |
| `verified` | boolean, not null, default `false` | flipped to `true` when 6-digit OTP is verified via `/v1/auth/verify-otp` |
| `reset_token_hash` | varchar(64) | SHA-256 + Base64 of opaque 32-byte reset token issued upon OTP verification; nulled upon password reset |
| `reset_token_expires_at` | timestamptz | 10-minute TTL from time of OTP verification |
| `created_at` | timestamptz, not null | `@CreationTimestamp` |

Indexes: `idx_password_reset_otps_lookup` on `(user_id, used, expires_at)`, `idx_password_reset_otps_reset_token` on `(reset_token_hash)`.

## Notes

- All profile aggregates share their PK with `users` via `@MapsId`; registration persists the `AppUser` first (which assigns the UUID), then the profile, which copies that id (`features/auth/service/AuthServiceImpl.java`).
- `@MapsId` one-to-one associations default to `LAZY` (`CLAUDE.md` §5.2).
- The `users.email` / `users.phone` unique constraints are the authority for duplicate-registration detection — `AuthServiceImpl` catches `DataIntegrityViolationException` and rethrows a typed domain exception rather than pre-checking with a SELECT (`CLAUDE.md` §10).
- Identity equality on every entity is by database `id` only (no `@Data` on entities — `CLAUDE.md` §5.2).
- Schema evolution is managed via Flyway migrations (`V1` through `V13`) with Hibernate `ddl-auto=validate`.
- **`spring.flyway.baseline-on-migrate=true` / `baseline-version=1` gotcha:** on any database Flyway finds non-empty with no `flyway_schema_history` table, it *stamps* a baseline row for `V1` without ever executing `V1`'s SQL. If such a database is later found to be missing one of `V1`'s tables (observed for `doctor_profiles_specialties` — see `docs/walkthroughs/2026-08-15_repair-baseline-missing-tables.md`), Flyway will never (re)create it, since `V1` is skipped and no later migration re-declares it. `V11__repair_baseline_missing_tables.sql` re-issues every `V1` table as `CREATE TABLE IF NOT EXISTS` to close that gap — safe no-op wherever `V1` actually ran, backfill wherever it didn't.