# 2026-08-12 — Patient profile feature: self-only GET/PUT + medical-history encryption at rest

## Date

2026-08-12

## Summary

Landed the first `patient` feature slice: a 1-to-1 profile per `PATIENT` account, auto-created inside the signup transaction, with two self-only endpoints (`GET` / `PUT /api/v1/patients/me`) that operate strictly on the authenticated principal. The free-text `medicalHistory` field is encrypted at rest with field-level AES-256-GCM (no new dependency — JCA `Cipher`), satisfying the PRD's encrypted-medical-history requirement and `docs/04-security.md`.

## Files changed

- `auth/service/AuthServiceImpl.java` — signup now calls `patientService.createEmptyProfile(saved)` inside the same transaction (a failed profile creation rolls back the whole signup).
- `patient/` (new feature package):
  - `controller/PatientController.java` — `GET /v1/patients/me`, `PUT /v1/patients/me` (full-replace semantics), `BaseResponseBody` envelope + localized messages.
  - `service/PatientService.java` + `service/PatientServiceImpl.java` — `createEmptyProfile`, `getMyProfile`, `updateMyProfile`; caller derived only from `SecurityContextHolder` (never from the request), `EntityNotFoundException` when no profile exists.
  - `repository/PatientRepository.java` — `JpaRepository<Patient, UUID>` + `findByUserId`.
  - `entity/Patient.java` — `@Entity @Table(name = "patient")`, extends `BaseEntity`, `@OneToOne` `AppUser`, `@Convert` medical-history field.
  - `enums/Gender.java` — `MALE`, `FEMALE`, `OTHER`, `PREFER_NOT_TO_SAY`.
  - `dto/request/UpdatePatientRequest.java` — record, Bean Validation (`@Past`, `@Size`).
  - `dto/response/PatientResponse.java` — record joining profile + account basics.
  - `mapper/PatientMapper.java` — entity → response.
  - `crypto/AesGcmTextEncryptor.java` — AES-256-GCM encrypt/decrypt, `base64(iv || ciphertext)`, fails fast at boot on missing/malformed key.
  - `crypto/MedicalHistoryAttributeConverter.java` — `AttributeConverter` applied only via `@Convert` on `medicalHistory`.
- `common/i18n/MessageKeys.java` + `src/main/resources/i18n/messages*.properties` (default/en/ar) — `error.patientProfileNotFound`, `patient.profile.fetched`, `patient.profile.updated`.
- `common/exception_handler/HealthCareExceptionHandler.java` — `EntityNotFoundException` → 404 `Fail` envelope.
- `src/main/resources/application-dev.properties` / `application-prod.properties` — `medical.history.encryption.key=${MEDICAL_HISTORY_ENCRYPTION_KEY}`.
- `.env.example` — `MEDICAL_HISTORY_ENCRYPTION_KEY` documented.
- `src/test/java/com/elevate/health_care/patient/PatientFlowIntegrationTest.java` — new Testcontainers + MockMvc suite (empty profile on signup, full round-trip, encryption-at-rest assertion via JDBC, PUT clears omitted fields, 401, 400). Existing `AuthFlowIntegrationTest` / `HealthCareApplicationTests` gained the encryption-key test property.

## API changes

New endpoints (both protected, self-only):

- `GET /api/v1/patients/me` → `200` `PatientResponse`, `404` when the account has no profile.
- `PUT /api/v1/patients/me` → `200` `PatientResponse`; full-replace semantics (omitted fields cleared); `400` on validation failure.

`docs/03-api-reference.md` updated with both endpoints and the signup side-effect note; `patient` removed from "Not yet built".

## Schema changes

No new migration — `V2__create_patient_table.sql` already existed (created in a previous session) and now has its first consumer. `docs/02-database-schema.md` updated: `V2` added to the migration table and the `patient` table documented. Backward-compatible (new table only, `validate` stays green).

## Security impact

- `medical_history` is encrypted at rest (AES-256-GCM, random IV per write, 128-bit tag); the key comes from `MEDICAL_HISTORY_ENCRYPTION_KEY` and the app fails to boot without a valid key. No plaintext in the DB, no key in the repo.
- Self-only object-level authorization: the service derives the account exclusively from the security principal; the URL carries no identifier. No new role/permission; `/v1/patients/me` is authenticated-only (nothing added to `publicApis()`).
- No PHI in logs (only opaque ids logged) or URLs. `docs/04-security.md` updated.

## Configuration

- New env var `MEDICAL_HISTORY_ENCRYPTION_KEY` (Base64, 32 bytes) wired via `medical.history.encryption.key` in both `dev` and `prod` profiles and documented in `.env.example`; `application-local.properties` is developer-owned and gitignored.

## Known limitations or follow-up tasks

- No role gate on `/v1/patients/me` yet — non-`PATIENT` accounts simply 404 (no profile). Revisit with a `hasRole('PATIENT')` guard once `DOCTOR`/`ADMIN` accounts exist.
- `medical_history` is the only encrypted column for now; other PHI fields (DOB, address, insurance) rely on at-rest DB encryption if/when required.
- `PUT` clears omitted fields by design; a future `PATCH` can add partial-update semantics.
- The `patient.dependent` relationship anticipated in `docs/04-security.md`/PRD is not yet modelled.
