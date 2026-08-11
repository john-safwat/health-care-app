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

## GET /api/main/hello — health smoke endpoint

Public. Returns the localized `home.hello` message (pre-auth placeholder; documented for completeness).

---

## Not yet built

- `POST /api/v1/auth/logout`, reset-password, MFA — deferred.
- `DOCTOR` / `CLINIC_ADMIN` / `ADMIN` registration/provisioning — deferred to the `admin` feature.
- `appointment`, `doctor`, `medical_record` feature endpoints.
