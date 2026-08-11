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

---

## GET /api/main/hello — health smoke endpoint

Public. Returns the localized `home.hello` message (pre-auth placeholder; documented for completeness).

---

## Not yet built

- `POST /api/v1/auth/logout`, reset-password, MFA — deferred.
- `DOCTOR` / `CLINIC_ADMIN` / `ADMIN` registration/provisioning — deferred to the `admin` feature.
- `patient`, `appointment`, `doctor`, `medical_record` feature endpoints.
