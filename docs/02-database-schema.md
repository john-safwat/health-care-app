# Database Schema

PostgreSQL, reached via `spring.datasource.url=${DATABASE_URL}` in both `dev` and `prod` (see `.env` / `.env.example`). `compose.yaml` defines a local Postgres container for optional local-only use, but Spring Boot's Docker Compose support is disabled (`spring.docker.compose.enabled=false`) in both profiles so the app always connects to whatever `DATABASE_URL` points at — the shared server DB by default — instead of auto-starting and binding to a local container. There is **no Flyway** on the classpath yet — schema is created by Hibernate `ddl-auto` (`update` in both `dev` and `prod` — `dev` was `create-drop` until 2026-08-14, but since `dev` now targets the same shared server database as `prod` rather than a disposable local container, `create-drop` would silently wipe every table on each boot; see the 2026-08-14 walkthrough). Per `CLAUDE.md` §5, Flyway should be added before this is anything other than a throwaway local sandbox; until then, this document is the authoritative written schema.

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
| `specialties` | collection table `doctor_profiles_specialties` (varchar) | `@ElementCollection` |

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
| `clinicId` | uuid, nullable | plain column today → future FK to a `clinics` table; not set at registration |

### `admin_profiles` — platform-wide admin (one-to-one with `users`)
Entity: `features/admin/entity/AdminProfile.java`. PK shared via `@MapsId`.

| column | type | notes |
| --- | --- | --- |
| `id` (= `user_id`) | uuid PK / FK → `users.id` | `@MapsId` |
| `department` | varchar | |
| `permissionsLevel` | varchar | |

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

## Notes

- All profile aggregates share their PK with `users` via `@MapsId`; registration persists the `AppUser` first (which assigns the UUID), then the profile, which copies that id (`features/auth/service/AuthServiceImpl.java`).
- `@MapsId` one-to-one associations default to `LAZY` (`CLAUDE.md` §5.2).
- The `users.email` / `users.phone` unique constraints are the authority for duplicate-registration detection — `AuthServiceImpl` catches `DataIntegrityViolationException` and rethrows a typed domain exception rather than pre-checking with a SELECT (`CLAUDE.md` §10).
- Identity equality on every entity is by database `id` only (no `@Data` on entities — `CLAUDE.md` §5.2).
- `refresh_tokens` was added the same way every other table in this project was — via Hibernate `ddl-auto`, no Flyway migration. Introducing Flyway now would mean hand-writing a baseline migration reproducing every existing table (a much larger, higher-risk change than this table); tracked as a follow-up, not bundled here.