# API Reference

All endpoints are versioned under `/api/v1`. Every response body is a `BaseResponseBody` envelope (`code`/`status`/`message`/`data` on success, `code`/`status`/`message`/`errors` on failure) — see [01-project-overview.md](01-project-overview.md). `204` responses have no body, per HTTP semantics.

**Note on `/api` prefix:** `server.servlet.context-path=/api` (`application.properties`) already prefixes every mapping — every `@RequestMapping`/`@GetMapping`/etc. in the controllers is written *without* `/api` (e.g. `@RequestMapping("/v1/patients")`), and the container adds it back. This reference always shows the effective, client-facing path (with `/api`), matching what a caller actually requests.

Every endpoint except those under **Auth** requires a valid `Authorization: Bearer <jwt>` header (`SecurityConfig`'s `.anyRequest().authenticated()`) **and** the listed role (`@PreAuthorize`, enforced via `@EnableMethodSecurity` — see [04-security.md](04-security.md)).

`{id}` path variables are opaque UUIDs — never PHI (CLAUDE.md §11). Every DTO below carries `@Size`/element/list-length bounds beyond what's shown here (anti-abuse caps, not business rules) — see the DTO source in `features/*/dto/` for the exact numbers; this reference lists only presence/type/business constraints.

## Auth (`features/auth/`)

No role required except where noted — `login`, `refresh`, `logout`, `register/patient`, and `register/doctor` are public (`SecurityConstants.publicApis()`); `register/clinic-admin` and `register/admin` require an authenticated `ADMIN` (`@PreAuthorize`, per-method — not self-service).

| Method | Path | Request body | Response body | Status | Role |
|---|---|---|---|---|---|
| POST | `/api/v1/auth/login` | `LoginRequest` | `AuthResponse` | 200 | — |
| POST | `/api/v1/auth/refresh` | `RefreshTokenRequest` | `AuthResponse` | 200 | — |
| POST | `/api/v1/auth/logout` | `RefreshTokenRequest` | — | 204 | — |
| POST | `/api/v1/auth/register/patient` | `RegisterPatientRequest` | `AuthResponse` | 201 (`Location: /api/v1/patients/me`) | — |
| POST | `/api/v1/auth/register/doctor` | `RegisterDoctorRequest` | `AuthResponse` | 201 (`Location: /api/v1/doctors/me`) | — |
| POST | `/api/v1/auth/register/clinic-admin` | `RegisterClinicAdminRequest` | `AuthResponse` | 201 | `ADMIN` |
| POST | `/api/v1/auth/register/admin` | `RegisterAdminRequest` | `AuthResponse` | 201 (`Location: /api/v1/admins/me`) | `ADMIN` |

```
AuthResponse(userId, email, name, roles: Set<UserRoles>, accessToken, refreshToken)
LoginRequest(email: @NotBlank @Email, password: @NotBlank @Size(max=72))
RefreshTokenRequest(refreshToken: @NotBlank)

RegisterPatientRequest(name, email, phone, password: @SecurePassword, dob: @Past, allergies: List<String>)
RegisterDoctorRequest(name, email, phone, password, bio, specialties: List<String>,
                       pricePerVisit: @NotNull @Positive @Digits(8,2),
                       credentials: @NotEmpty List<CredentialInput{title: @NotBlank, issuer, year: @Min(1900)}>)
RegisterClinicAdminRequest(name, email, phone, password, permissionsLevel: @NotBlank)
RegisterAdminRequest(name, email, phone, password, department: @NotBlank, permissionsLevel: @NotBlank)
```

- `accessToken` — short-lived JWT, sent as `Authorization: Bearer <accessToken>` on every other endpoint.
- `refreshToken` — longer-lived JWT, used only against `/refresh`; tracked server-side (`RefreshToken` entity, see [02-database-schema.md](02-database-schema.md)) so it can be revoked before its natural expiry.
- `/refresh` **rotates**: the presented refresh token is revoked and a new access+refresh pair is minted and returned. Presenting an already-rotated (or unknown/logged-out) refresh token a second time is rejected as reuse — `InvalidCredentialsException` (401), same as any other failed auth.
- `/logout` revokes the presented refresh token. Idempotent — an unknown or already-revoked token is not an error, still 204.
- `password` on `LoginRequest` is capped at 72 chars but not run through the full `@SecurePassword` complexity/HIBP policy — a stored password may predate that policy and must still authenticate.
- `SecurePassword` (registration DTOs) additionally caps length at 72 chars (`BCryptPasswordEncoder`'s hard hashing limit) and runs the HIBP-compromise check — see [04-security.md](04-security.md).

## Patient (`features/patient/`)

Self-service only: `patientId` is always the authenticated principal's id (`PatientProfile.id == AppUser.id` via `@MapsId`) — a patient can only read/write their own profile and dependents. Required role: `PATIENT`.

| Method | Path | Request body | Response body | Status |
|---|---|---|---|---|
| GET | `/api/v1/patients/me` | — | `PatientProfileResponse` | 200 |
| PATCH | `/api/v1/patients/me` | `PatientProfileUpdateRequest` | `PatientProfileResponse` | 200 |
| POST | `/api/v1/patients/me/dependents` | `DependentRequest` | `DependentResponse` | 201 (`Location` header) |
| PATCH | `/api/v1/patients/me/dependents/{dependentId}` | `DependentRequest` | `DependentResponse` | 200 |
| DELETE | `/api/v1/patients/me/dependents/{dependentId}` | — | — | 204 |

```
PatientProfileResponse(id, name, email, phone, dob, allergies: List<String>, insurance: InsuranceResponse, dependents: List<DependentResponse>)
InsuranceResponse(providerName, policyNumber, groupNumber, validUntil)
DependentResponse(id, name, dob, relationship: DependentRelationship)

PatientProfileUpdateRequest(dob: @Past LocalDate, allergies: List<String>, insurance: InsuranceRequest)
InsuranceRequest(providerName, policyNumber, groupNumber, validUntil)
DependentRequest(name: @NotBlank, dob: @NotNull @Past, relationship: @NotNull DependentRelationship)
```

`name`/`email`/`phone` come from the linked `AppUser` — account-level fields, not editable through this profile (no account-edit endpoint exists yet).

## Doctor (`features/doctor/`)

Self-service only: `doctorId` is always the authenticated principal's id (`DoctorProfile.id == AppUser.id` via `@MapsId`). Required role: `DOCTOR`.

| Method | Path | Request body | Response body | Status |
|---|---|---|---|---|
| GET | `/api/v1/doctors/me` | — | `DoctorProfileResponse` | 200 |
| PATCH | `/api/v1/doctors/me` | `DoctorProfileUpdateRequest` | `DoctorProfileResponse` | 200 |
| POST | `/api/v1/doctors/me/credentials` | `CredentialRequest` | `CredentialResponse` | 201 (`Location` header) |
| DELETE | `/api/v1/doctors/me/credentials/{credentialId}` | — | — | 204 |

```
DoctorProfileResponse(id, name, email, phone, bio, specialties: List<String>, pricePerVisit, credentials: List<CredentialResponse>)
CredentialResponse(id, title, issuer, year)

DoctorProfileUpdateRequest(bio, specialties: List<String>, pricePerVisit: @Positive BigDecimal)
CredentialRequest(title: @NotBlank, issuer, year)
```

`name`/`email`/`phone` come from the linked `AppUser`. `pricePerVisit`/`bio`/`specialties` are the only self-editable flat fields; credentials are add/remove only (no in-place edit) through the sub-resource endpoints.

## Admin (`features/admin/`)

Self-service only: `adminId` is always the authenticated principal's id (`AdminProfile.id == AppUser.id` via `@MapsId`). Required role: `ADMIN`. Scoped to the platform-wide `AdminProfile` only — `ClinicAdminProfile` has no controller yet.

| Method | Path | Request body | Response body | Status |
|---|---|---|---|---|
| GET | `/api/v1/admins/me` | — | `AdminProfileResponse` | 200 |
| PATCH | `/api/v1/admins/me` | `AdminProfileUpdateRequest` | `AdminProfileResponse` | 200 |

```
AdminProfileResponse(id, name, email, phone, department, permissionsLevel)
AdminProfileUpdateRequest(department)
```

`permissionsLevel` is deliberately **not** in `AdminProfileUpdateRequest` — a self-service permission-level edit would let an admin escalate their own privileges. Changing it is left for a future admin-provisioning endpoint.

## Error responses

Every handled exception maps to a `BaseResponseBody.Fail` envelope via `HealthCareExceptionHandler`:

| Exception | Status | Localized message key |
|---|---|---|
| `EntityNotFoundException` | 404 | `error.entityNotFound` |
| `MethodArgumentNotValidException` (`@Valid` failure) | 400 | `error.validation` (+ field `errors`) |
| `AuthenticationException` | 401 | `error.unauthorized` |
| `AccessDeniedException` (wrong role) | 403 | `error.forbidden` |

`EntityNotFoundException` is thrown by every `/me` lookup as a defensive `findById(...).orElseThrow(...)` — in practice a profile always exists for an authenticated user of the matching role (registration creates the `AppUser` and its profile together), so this is a safety net, not an expected path.

## Not built yet (tracked, out of scope of this pass)

- A `ClinicAdminProfile` controller/DTOs (no `/register/clinic-admin` counterpart profile endpoint — the registration endpoint exists, but there's nowhere to `GET`/`PATCH` the resulting profile yet).
- Admin browsing/managing *other* users' profiles (list/search patients, doctors, …) — a platform-console feature, not "the admin's own profile."
- A public "browse doctors" endpoint (e.g. for a patient booking an appointment) — belongs to a future `appointment` feature.
- Refresh-token cleanup — revoked/expired `refresh_tokens` rows are never purged (no scheduled job).
- "Revoke all sessions" (bulk-revoke every refresh token for a user) — `/logout` only revokes the one presented token.
