# API Reference

Base path: `/api/v1` (the `server.servlet.context-path=/api` prefix + the `/v1` version prefix). `server.port` is `8022` by default.

## Response envelope

Every endpoint — success or failure — returns the `BaseResponseBody` envelope
(`common/respose/BaseResponseBody.java`):

- Success: `{ "code": 200, "status": "200 OK", "message": "...", "data": { ... } }`
- Failure: `{ "code": 409, "status": "409 CONFLICT", "message": "...", "errors": [ ... ] }` (`errors` only present on validation failures)

Messages are localized from the request's `Accept-Language` header (English default, Arabic supported — see [05-localization.md](05-localization.md)). Status codes follow `CLAUDE.md` §8.

**Protected-endpoint auth failures** also use the failure envelope, even though they never reach a controller:

- `401` — no credentials, or an invalid/expired bearer token. Written by `common/security/RestAuthenticationEntryPoint` (filter-level rejection) or by `HealthCareExceptionHandler`'s `JwtException` handler (token-parsing errors surfaced from `JWTAuthFilter`).
- `403` — authenticated but not authorized (once role rules exist). Written by `common/security/RestAccessDeniedHandler`.

Both resolve the message through the same `MessageSource`/`Accept-Language` path, so the shape is identical to the examples above (e.g. `{ "code": 401, "status": "401 UNAUTHORIZED", "message": "Authentication failed." }`).

## Authentication

All `/v1/auth/*` endpoints are public (`SecurityConstants.publicApis()`). Every other endpoint requires a `Bearer` access token.

**Token payloads.** Every token carries a `type` claim distinguishing it as `access` or `refresh`. Access tokens carry `id`, `name` (the username/email), `email`, `roles`, and `type=access`; refresh tokens carry only `id` and `type=refresh`. Both are HMAC-signed (`jwt.secret`), with lifetimes configured by `jwt.token.expiry.time` (access, default 1h) and `jwt.refresh.token.expiry.time` (refresh, default 7d). The `type` claim is enforced: `POST /v1/auth/refresh` rejects any token that is not `type=refresh`, so a valid access token can never be rotated through the refresh endpoint.

**Self-signup is `PATIENT` only** — the `SignupRequest` has no `role` field and the service always creates a `PATIENT` account. `DOCTOR` / `CLINIC_ADMIN` / `ADMIN` accounts are provisioned through an admin-managed flow (not yet built), never self-assigned.

---

## POST /api/v1/auth/signup — register

Public. Creates a `PATIENT` account and returns an access + refresh token pair.

Request:

```json
{
  "name": "Ahmed Patient",
  "email": "ahmed@example.com",
  "password": "StrongPass123!",
  "phone": "01000000001"
}
```

- `name` — required, non-blank.
- `email` — required, valid email. Normalized to lowercase before storing/lookup, so signup and login are case-insensitive.
- `password` — required, 8–100 chars.
- `phone` — optional; unique when provided.

Response `201 Created`:

```json
{
  "code": 201,
  "status": "201 CREATED",
  "message": "Account created successfully.",
  "data": {
    "accessToken": "...",
    "refreshToken": "...",
    "tokenType": "Bearer",
    "expiresIn": 3600000,
    "user": { "id": "...", "name": "Ahmed Patient", "email": "ahmed@example.com", "phone": "01000000001", "roles": ["PATIENT"] }
  }
}
```

Errors: `400` (validation), `409` (email or phone already registered).

## POST /api/v1/auth/login — authenticate

Public. Verifies email + password (BCrypt) and returns a fresh token pair.

Request:

```json
{
  "email": "ahmed@example.com",
  "password": "StrongPass123!"
}
```

Response `200 OK` — same `data` shape as signup.

Errors: `400` (validation), `401` (unknown email or wrong password — generic "Authentication failed" message, never reveals which).

## POST /api/v1/auth/refresh — rotate tokens

Public (the refresh token itself is the credential). Validates the refresh token — including that it is `type=refresh` (an access token is rejected with `401`) — reloads the user, and returns a fresh access + refresh pair (stateless rotation — no server-side token store).

Request:

```json
{ "refreshToken": "..." }
```

Response `200 OK` — same `data` shape as signup.

Errors: `400` (validation), `401` (invalid, malformed, or expired refresh token).

> **Signup side-effect:** `POST /api/v1/auth/signup` also creates the caller's empty `patient` profile row (1-to-1 with the account) inside the same transaction — see `patient` below. If that profile creation fails, the whole signup rolls back.

---

## GET /api/v1/patients/me — own profile

Protected (Bearer access token required). Returns the authenticated caller's **own** patient profile, joined with the account-level basics (`name`/`email`/`phone` from `AppUser`). The lookup is scoped entirely to the authenticated principal — the URL carries no identifier and the service never trusts a caller-supplied id — so a user can only ever see their own profile (`CLAUDE.md` §11). `medicalHistory` is returned in plaintext to its owner (decrypted by the entity's attribute converter).

Response `200 OK`:

```json
{
  "code": 200,
  "status": "200 OK",
  "message": "Patient profile retrieved successfully.",
  "data": {
    "id": "…",
    "userId": "…",
    "name": "Ahmed Patient",
    "email": "ahmed@example.com",
    "phone": "01000000001",
    "dateOfBirth": null,
    "gender": null,
    "address": null,
    "insuranceProvider": null,
    "policyNumber": null,
    "medicalHistory": null
  }
}
```

A freshly registered account already has an empty profile (auto-created at signup), so `200` is the normal response. `404` is returned only in the edge case where a `PATIENT` account has no profile row.

Errors: `401` (missing/invalid bearer token), `404` (no profile for the account).

## PUT /api/v1/patients/me — update own profile

Protected (Bearer access token required). **Full-replace (`PUT`) semantics — this is NOT a partial update.**

> **Read this before consuming the endpoint.** `PUT` replaces the **entire** profile: any field you omit (or set to `null`) is **cleared** on the server. To update one field without touching the others, you must **send every field you want to keep** along with the change. Example: to change only `address`, send the full current profile with the new `address` — sending `{"address": "..."}` alone wipes `dateOfBirth`, `gender`, `insuranceProvider`, `policyNumber`, and `medicalHistory`.
>
> If the mobile/web team needs true partial updates (e.g. "change just the address"), that is a separate **`PATCH`** endpoint — not planned yet. Raise it when the requirement is real; until then treat `PUT /v1/patients/me` as full-replace only.

All fields are optional in the payload (optional = each may be omitted, but omitting one clears it):

```json
{
  "dateOfBirth": "1990-05-20",
  "gender": "MALE",
  "address": "Cairo, Egypt",
  "insuranceProvider": "Insurance Co",
  "policyNumber": "POL-123",
  "medicalHistory": "Asthma. Allergic to penicillin."
}
```

- `dateOfBirth` — ISO `yyyy-MM-dd`, must be a past date (`@Past`).
- `gender` — `MALE` | `FEMALE` | `OTHER` | `PREFER_NOT_TO_SAY` (`patient/enums/Gender`).
- `address` — max 255 chars (matches `patient.address varchar(255)`).
- `insuranceProvider`, `policyNumber` — max 255 chars.
- `medicalHistory` — free text (max 20000 chars); **encrypted at rest** with AES-256-GCM (field-level, per `04-security.md`); returned in plaintext only to its owner.

Response `200 OK` — same `data` shape as `GET /api/v1/patients/me`.

Errors: `400` (validation), `401` (missing/invalid bearer token), `404` (no profile for the account).

---

---

## Doctor & specialty

The `doctor` feature (`doctor/`) manages doctor profiles, weekly availability and the public search/browse directory. The `specialty` feature (`specialty/`) owns the `specialty` reference data that powers the doctor-search filter — it is a separate top-level feature package at the same level as `doctor`. Self-management endpoints (`/v1/doctors/me*`) require a **`DOCTOR`-role** account; search/browse is **public-read to any authenticated user**. Specialties are read by any authenticated user but **written only by an `ADMIN`** (the first `ADMIN`-gated endpoints).

> **DOCTOR accounts are not self-service** — self-signup creates `PATIENT` only (see `auth` above). A `DOCTOR` account must already exist (admin-provisioning flow not yet built) before the self-management endpoints can be used; the search/browse endpoints work with any account, including a `PATIENT`.

### GET /api/v1/doctors/me — own doctor profile

Protected (`DOCTOR` role required). Returns the caller's own professional profile joined with the account-level basics (`name`/`email`/`phone` from `AppUser`). Scoped entirely to the authenticated principal.

Response `200 OK`:

```json
{
  "code": 200,
  "status": "200 OK",
  "message": "Doctor profile retrieved successfully.",
  "data": {
    "id": "…",
    "userId": "…",
    "name": "Dr Sara Hassan",
    "email": "sara.doctor@example.com",
    "phone": "01000000002",
    "bio": null,
    "certifications": null,
    "yearsOfExperience": null,
    "consultationPrice": null,
    "gender": null,
    "onLeave": false,
    "specialties": [],
    "availability": []
  }
}
```

Errors: `401` (missing/invalid bearer token), `403` (authenticated but not a `DOCTOR`), `404` (no doctor profile yet — unlike patients, a `DOCTOR` row is **not** auto-created; it appears on the first `PUT /v1/doctors/me`).

### PUT /api/v1/doctors/me — create/update own doctor profile

Protected (`DOCTOR` role required). **Upsert + full-replace (`PUT`) semantics — this is NOT a partial update.** Creates the profile row on first call; on every call, any field you omit (or set to `null`) is **cleared** on the server. Send every field you want to keep.

All fields optional (optional = each may be omitted, but omitting one clears it; `onLeave` omitted/null resets to `false`; `specialtyIds` omitted/null clears the specialties):

```json
{
  "bio": "Cardiologist with 10 years of experience.",
  "certifications": "Board Certified",
  "yearsOfExperience": 10,
  "consultationPrice": 100.00,
  "gender": "MALE",
  "onLeave": false,
  "specialtyIds": ["11111111-1111-1111-1111-111111111101"]
}
```

- `bio`, `certifications` — free text, max 2000 chars.
- `yearsOfExperience` — non-negative integer.
- `consultationPrice` — non-negative decimal, max 8 integer + 2 fraction digits.
- `gender` — `MALE` | `FEMALE` | `OTHER` | `PREFER_NOT_TO_SAY` (`common/enums/Gender`).
- `onLeave` — boolean; `true` excludes the doctor from search results by default (see `GET /v1/doctors`).
- `specialtyIds` — UUIDs referencing seeded `specialty` rows (see `GET /v1/specialties`).

Response `200 OK` — same `data` shape as `GET /v1/doctors/me`.

Errors: `400` (validation), `401` (missing/invalid bearer token), `403` (not a `DOCTOR`), `404` (unknown `specialtyId`).

### GET /api/v1/doctors/me/availability — own weekly availability

Protected (`DOCTOR` role required). Returns the caller's weekly recurring schedule, sorted by `dayOfWeek` then `startTime`.

Response `200 OK`:

```json
{
  "code": 200,
  "status": "200 OK",
  "message": "Availability schedule retrieved successfully.",
  "data": [
    { "id": "…", "dayOfWeek": "MONDAY", "startTime": "09:00", "endTime": "17:00" }
  ]
}
```

Errors: `401` (missing/invalid bearer token), `403` (not a `DOCTOR`), `404` (no doctor profile yet).

### PUT /api/v1/doctors/me/availability — replace own weekly availability

Protected (`DOCTOR` role required). **Full-replace of the whole slot list (idempotent)** — send the complete schedule; slots not in the payload are removed. Requires an existing profile (`404` otherwise).

Request — an array of slots; `startTime` must be strictly before `endTime`:

```json
[
  { "dayOfWeek": "MONDAY", "startTime": "09:00", "endTime": "17:00" },
  { "dayOfWeek": "WEDNESDAY", "startTime": "09:00", "endTime": "13:00" }
]
```

- `dayOfWeek` — required, `MONDAY`…`SUNDAY`.
- `startTime`, `endTime` — required, `HH:mm` (24-hour).

Response `200 OK` — same `data` shape as `GET /v1/doctors/me/availability`.

Errors: `400` (validation — including `startTime` at/after `endTime`), `401`, `403`, `404` (no doctor profile yet).

### GET /api/v1/doctors — search/browse doctors

Protected (any authenticated user). Paginated, filterable directory of doctor profiles. **On-leave doctors are excluded by default** (`excludeOnLeave=true`); pass `excludeOnLeave=false` to include them. Results are sorted by doctor name ascending by default (`sort=user.name`).

Query params:

| Param | Type | Default | Notes |
|---|---|---|---|
| `specialtyId` | UUID | — | Filter to doctors with this specialty |
| `gender` | `MALE` / `FEMALE` / `OTHER` / `PREFER_NOT_TO_SAY` | — | Filter by doctor gender |
| `minPrice` | decimal | — | `consultationPrice >=` |
| `maxPrice` | decimal | — | `consultationPrice <=` |
| `excludeOnLeave` | boolean | `true` | `false` includes on-leave doctors |
| `page` / `size` / `sort` | — | `0` / `20` / `user.name,asc` | Spring `Pageable` |

Response `200 OK` — `data` is a Spring `Page` (`content`, `totalElements`, `totalPages`, `number`, `size`, `numberOfElements`, `first`, `last`, `sort`, `pageable`, `empty`):

```json
{
  "code": 200,
  "status": "200 OK",
  "message": "Search results returned successfully.",
  "data": {
    "content": [
      {
        "id": "…",
        "name": "Dr Sara Hassan",
        "gender": "FEMALE",
        "yearsOfExperience": 10,
        "consultationPrice": 100.00,
        "onLeave": false,
        "specialties": [ { "id": "…", "name": "Cardiology" } ]
      }
    ],
    "totalElements": 1,
    "totalPages": 1,
    "number": 0,
    "size": 20,
    "numberOfElements": 1,
    "first": true,
    "last": true,
    "empty": false,
    "sort": { "sorted": true, "empty": false, "unsorted": false },
    "pageable": { "page": 0, "size": 20, "sort": { "sorted": true, "empty": false, "unsorted": false } }
  }
}
```

Errors: `400` (invalid filter value — e.g. a non-UUID `specialtyId`, a bad enum/price — via `MethodArgumentTypeMismatchException`), `401`.

### GET /api/v1/doctors/{id} — public doctor profile

Protected (any authenticated user). Returns a single doctor's full profile by id — including on-leave doctors (the `onLeave` flag tells the client they're unavailable). Same `data` shape as `GET /v1/doctors/me`.

Errors: `401`, `404` (unknown doctor id).

### GET /api/v1/specialties — list medical specialties

Protected (any authenticated user). Read-only reference data used to build the doctor-search specialty filter. Returns the specialties sorted by name:

```json
{
  "code": 200,
  "status": "200 OK",
  "message": "Specialties retrieved successfully.",
  "data": [ { "id": "…", "name": "Cardiology" }, { "id": "…", "name": "Dentistry" } ]
}
```

Errors: `401`.

### POST /api/v1/specialties — create a specialty

Protected (**`ADMIN` role required**). Creates a specialty. The name is trimmed; matching is **case-sensitive** (a distinct case is a distinct name), mirroring the `UNIQUE` constraint on `specialty.name`.

Request:

```json
{ "name": "Radiology" }
```

- `name` — required, non-blank, max 255 chars.

Response `201 Created` with a `Location` header (`/v1/specialties/{id}`) and the created row in the envelope `data`:

```json
{
  "code": 201,
  "status": "201 CREATED",
  "message": "Specialty created successfully.",
  "data": { "id": "…", "name": "Radiology" }
}
```

Errors: `400` (validation), `401` (missing/invalid bearer token), `403` (not an `ADMIN`), `409` (name already exists).

### PUT /api/v1/specialties/{id} — rename a specialty

Protected (**`ADMIN` role required**). Full-replace of the name (`{id}` unchanged). Same uniqueness rule as `POST` — renaming onto an existing name is a `409`.

Response `200 OK` — same `data` shape as `POST`, with `message` "Specialty updated successfully."

Errors: `400` (validation), `401`, `403`, `404` (unknown id), `409` (another specialty already has the name).

### DELETE /api/v1/specialties/{id} — delete a specialty

Protected (**`ADMIN` role required**). Deletes the specialty. While any doctor still references it (FK from `doctor_specialty`), the delete is rejected with `409`.

Response `204 No Content` (no body).

Errors: `401`, `403`, `404` (unknown id), `409` (still referenced by a doctor).

---

## GET /api/main/hello — health smoke endpoint

Public. Returns the localized `home.hello` message (pre-auth placeholder; documented for completeness).

---

## Not yet built

- `POST /api/v1/auth/logout`, reset-password, MFA — deferred.
- `DOCTOR` / `CLINIC_ADMIN` / `ADMIN` registration/provisioning — deferred to the `admin` feature. Until it lands, `DOCTOR` accounts can only be created directly in the database (no self-service path).
- `appointment`, `medical_record` feature endpoints.
