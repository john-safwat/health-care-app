# 2026-08-11 — `auth` feature package hierarchy (on the `auth` branch)

## Date
2026-08-11

## Summary
The `auth` feature's classes were reorganised into sub-packages so every layer has its own directory, matching `CLAUDE.md` §1's feature-first layout the same way future features (`patient`, `appointment`, …) are expected to look. The entity and enum previously sat flat in `com.elevate.health_care.auth` (a leftover of the earlier `features/auth/` move), and the controller plus both service classes sat there too. This change moves them into `entity/`, `enums/`, `controller/`, and `service/`, leaves `mapper/` and `repository/` as they were, and splits `dto/` into `dto/request/` (inbound payloads) and `dto/response/` (outbound shapes). Only packages, imports, and docs changed — no behaviour, endpoints, or schema touched.

> Note: the package is `enums/`, not `enum/` — `enum` is a reserved keyword in Java and cannot be a package segment.

## Files changed

### Moved (content unchanged except `package`/`import` lines)

- `auth/AppUser.java` → **`auth/entity/AppUser.java`** — package `com.elevate.health_care.auth.entity`; now imports `com.elevate.health_care.auth.enums.UserRoles`.
- `auth/UserRoles.java` → **`auth/enums/UserRoles.java`** — package `com.elevate.health_care.auth.enums`.
- `auth/AuthController.java` → **`auth/controller/AuthController.java`** — package `com.elevate.health_care.auth.controller`; now imports `com.elevate.health_care.auth.service.AuthService`.
- `auth/AuthService.java` → **`auth/service/AuthService.java`** — package `com.elevate.health_care.auth.service`.
- `auth/AuthServiceImpl.java` → **`auth/service/AuthServiceImpl.java`** — package `com.elevate.health_care.auth.service`; now imports `auth.entity.AppUser` + `auth.enums.UserRoles`.
- `auth/dto/LoginRequest.java`, `auth/dto/RefreshTokenRequest.java`, `auth/dto/SignupRequest.java` → **`auth/dto/request/`** — package `com.elevate.health_care.auth.dto.request`.
- `auth/dto/AuthResponse.java`, `auth/dto/AuthUserResponse.java` → **`auth/dto/response/`** — package `com.elevate.health_care.auth.dto.response`.

### Import-only updates

- `auth/mapper/AuthMapper.java` — DTO imports → `com.elevate.health_care.auth.dto.response.*` (`AuthResponse`, `AuthUserResponse`).
- `auth/repository/AuthRepository.java` — `AppUser` import → `com.elevate.health_care.auth.entity.AppUser`.
- `auth/controller/AuthController.java` — request DTO imports → `auth.dto.request.*`, `AuthResponse` → `auth.dto.response.AuthResponse`.
- `auth/service/AuthService.java` + `AuthServiceImpl.java` — request DTO imports → `auth.dto.request.*`, `AuthResponse` → `auth.dto.response.AuthResponse`.
- `common/security/JWTService.java` — `AppUser` import → `com.elevate.health_care.auth.entity.AppUser`.
- `common/audit/AuditorAwareImpl.java` — javadoc reference `auth.AppUser` → `auth.entity.AppUser` (comment only).

### Resulting hierarchy

```
auth/
├── controller/   AuthController
├── dto/
│   ├── request/  LoginRequest, RefreshTokenRequest, SignupRequest
│   └── response/ AuthResponse, AuthUserResponse
├── entity/       AppUser
├── enums/        UserRoles
├── mapper/       AuthMapper
├── repository/   AuthRepository
└── service/      AuthService, AuthServiceImpl
```

## API changes
None — `POST /v1/auth/signup`, `/login`, `/refresh` are unchanged in shape and behaviour. `docs/03-api-reference.md` needed no edit.

## Schema changes
None — no migration, no entity mapping change.

## Security impact
None — roles, authorities, and the JWT chain are untouched.

## Configuration
None.

## Known limitations or follow-up tasks
- The earlier `2026-08-08_jwt-auth-wiring.md` and `2026-08-11_auth-feature-refactor.md` walkthroughs still reference the old `features/auth/enitity/` and flat `auth/` locations — kept as historical records, as before.
