# Database Schema

## Overview

Schema evolution is managed by **Flyway** migrations under `src/main/resources/db/migration/` (`V<version>__<description>.sql`). `spring.jpa.hibernate.ddl-auto` is `validate` in every profile (`CLAUDE.md` §5.1) — Hibernate verifies that the schema matches the entity model at boot and never mutates it. Spring Data JPA (`@Entity` + `JpaRepository`) is the primary persistence mechanism for domain aggregates.

## Migrations

| Version | Description | Backward-compatible |
|---------|-------------|---------------------|
| `V1__create_user_and_user_roles_tables.sql` | Creates the `user` and `user_roles` tables backing the `auth` feature's `AppUser` entity | — (initial schema) |
| `V2__create_patient_table.sql` | Creates the `patient` table backing the `patient` feature's `Patient` entity (1-to-1 profile per `user`) | Yes — new table only, no change to existing tables |

The database is Postgres; all timestamp columns are `timestamptz` (`CLAUDE.md` §13).

## Tables

### `user` — `auth.entity.AppUser`

Backs `AppUser` (`@Entity @Table(name = "\"user\"")`, extends `BaseEntity` for auditing).

| Column | Type | Notes |
|--------|------|-------|
| `id` | `uuid` | PK, assigned by the app (`@GeneratedValue(strategy = GenerationType.UUID)`) |
| `email` | `varchar(255)` | `UNIQUE` |
| `password` | `varchar(255)` | BCrypt hash — never plaintext (`CLAUDE.md` §11) |
| `name` | `varchar(255)` | |
| `phone` | `varchar(255)` | `UNIQUE` |
| `created_at` | `timestamptz` | NOT NULL, auditing (`BaseEntity`) |
| `created_by` | `varchar(255)` | NOT NULL, auditing (`BaseEntity`) |
| `updated_at` | `timestamptz` | NOT NULL, auditing (`BaseEntity`) |
| `updated_by` | `varchar(255)` | auditing (`BaseEntity`) |

> **`"user"` is a PostgreSQL reserved word** and must always be quoted in SQL. The table is created quoted by the Flyway migration, and `AppUser` maps `@Table(name = "\"user\"")` so Hibernate emits it quoted in queries (`select ... from "user"`). Without the entity-level quoting, Hibernate generates `from user` (unquoted), which Postgres resolves to the keyword — the query fails at runtime with `column <alias>.id does not exist` even though `ddl-auto=validate` passes (schema validation looks the name up through the metadata catalog). Keep the quoting when writing any future migration that touches this table.

### `user_roles` — `auth.entity.AppUser.roles` (`@ElementCollection`)

| Column | Type | Notes |
|--------|------|-------|
| `user_id` | `uuid` | NOT NULL, FK → `"user"(id)` |
| `role` | `varchar(255)` | NOT NULL, `CHECK (role IN ('PATIENT','DOCTOR','CLINIC_ADMIN','ADMIN'))` |

PK is `(user_id, role)`. Fetched `EAGER` on the entity (roles back `getAuthorities()`; see `docs/04-security.md`).

### `patient` — `patient.entity.Patient`

Backs `Patient` (`@Entity @Table(name = "patient")`, extends `BaseEntity` for auditing). One profile per `PATIENT` account — 1-to-1 with `user` (created by `V2`, `uq_patient_user` unique on `user_id`). A fresh row is created automatically right after signup (`AuthServiceImpl` → `PatientService.createEmptyProfile`), so a signed-up patient always has a profile.

| Column | Type | Notes |
|--------|------|-------|
| `id` | `uuid` | PK, assigned by the app (`@GeneratedValue(strategy = GenerationType.UUID)`) |
| `user_id` | `uuid` | NOT NULL, `UNIQUE`, FK → `"user"(id)` (1-to-1) |
| `date_of_birth` | `date` | |
| `gender` | `varchar(255)` | `patient/enums/Gender` (`MALE`, `FEMALE`, `OTHER`, `PREFER_NOT_TO_SAY`) |
| `address` | `varchar(255)` | |
| `insurance_provider` | `varchar(255)` | |
| `policy_number` | `varchar(255)` | |
| `medical_history` | `text` | **Encrypted at rest** — AES-256-GCM ciphertext, wire format `base64(iv || ciphertext)`, written/read via `MedicalHistoryAttributeConverter`. Never stores plaintext |
| `created_at` | `timestamptz` | NOT NULL, auditing (`BaseEntity`) |
| `created_by` | `varchar(255)` | NOT NULL, auditing (`BaseEntity`) |
| `updated_at` | `timestamptz` | NOT NULL, auditing (`BaseEntity`) |
| `updated_by` | `varchar(255)` | auditing (`BaseEntity`) |

> **Encryption note:** the entity attribute `medicalHistory` holds plaintext in the JPA layer (the converter decrypts on read / encrypts on write); only the database column holds ciphertext. The key comes from `MEDICAL_HISTORY_ENCRYPTION_KEY` (`medical.history.encryption.key`) — a missing or malformed key fails the app at boot (`AesGcmTextEncryptor` constructor, `CLAUDE.md` §4). See `04-security.md`.

## Zero-downtime rules

Per `CLAUDE.md` §5.3: never combine a column removal/rename with the release that stops using it; adding a `NOT NULL` column to a populated table needs a default or backfill; never edit an already-applied migration — ship a new `V<n>` instead.
