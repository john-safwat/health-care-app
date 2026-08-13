# API Reference

All endpoints are versioned under `/api/v1`. Every response body is a `BaseResponseBody` envelope (`code`/`status`/`message`/`data` on success, `code`/`status`/`message`/`errors` on failure) — see [01-project-overview.md](01-project-overview.md). `204` responses have no body, per HTTP semantics.

Every endpoint below requires a valid `Authorization: Bearer <jwt>` header (`SecurityConfig`'s `.anyRequest().authenticated()`) **and** the listed role (`@PreAuthorize`, enforced via `@EnableMethodSecurity` — see [04-security.md](04-security.md)). There is no `AuthController` yet (no register/login/refresh endpoints), so these routes are not currently reachable end-to-end — see Known gaps in [04-security.md](04-security.md).

`{id}` path variables are opaque UUIDs — never PHI (CLAUDE.md §11).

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

- `AuthController` — no HTTP entry point for `AuthServiceImpl.login`/`register*` (see [04-security.md](04-security.md) Known gaps).
- A `ClinicAdminProfile` controller/DTOs.
- Admin browsing/managing *other* users' profiles (list/search patients, doctors, …) — a platform-console feature, not "the admin's own profile."
- A public "browse doctors" endpoint (e.g. for a patient booking an appointment) — belongs to a future `appointment` feature.
