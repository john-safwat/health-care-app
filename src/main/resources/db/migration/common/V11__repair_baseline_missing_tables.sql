-- V11__repair_baseline_missing_tables.sql
-- Repairs environments where spring.flyway.baseline-on-migrate=true stamped V1 as a
-- baseline (schema history row inserted) without ever executing its SQL, because the
-- database already had a flyway_schema_history-less schema from the pre-Flyway
-- ddl-auto=update era. If any of V1's tables were absent from that legacy schema —
-- observed for doctor_profiles_specialties — Flyway will never create them, since V1
-- itself is skipped and no later migration re-declares them.
--
-- Every statement below is copied verbatim from V1__baseline_existing_schema.sql and is
-- IF NOT EXISTS, so on a database where V1 genuinely ran (fresh dev/test databases) this
-- migration is a guaranteed no-op; it only backfills what a baselined environment is
-- actually missing.

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) UNIQUE,
    password VARCHAR(255),
    name VARCHAR(255),
    phone VARCHAR(255) UNIQUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE,
    updated_by VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    "role" VARCHAR(255) NOT NULL,
    PRIMARY KEY (user_id, "role")
);

CREATE TABLE IF NOT EXISTS patient_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    dob DATE,
    provider_name VARCHAR(255),
    policy_number VARCHAR(255),
    group_number VARCHAR(255),
    valid_until DATE
);

CREATE TABLE IF NOT EXISTS patient_profiles_allergies (
    patient_profile_user_id UUID NOT NULL REFERENCES patient_profiles(user_id) ON DELETE CASCADE,
    allergies VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS patient_dependents (
    id UUID PRIMARY KEY,
    patient_id UUID REFERENCES patient_profiles(user_id) ON DELETE CASCADE,
    name VARCHAR(255),
    dob DATE,
    relationship VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS doctor_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    bio CLOB,
    price_per_visit NUMERIC(38, 2)
);

CREATE TABLE IF NOT EXISTS doctor_profiles_specialties (
    doctor_profile_user_id UUID NOT NULL REFERENCES doctor_profiles(user_id) ON DELETE CASCADE,
    specialties VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS doctor_credentials (
    id UUID PRIMARY KEY,
    doctor_profile_id UUID REFERENCES doctor_profiles(user_id) ON DELETE CASCADE,
    title VARCHAR(255),
    issuer VARCHAR(255),
    "year" INTEGER
);

CREATE TABLE IF NOT EXISTS clinic_admin_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    permissions_level VARCHAR(255),
    clinic_id UUID
);

CREATE TABLE IF NOT EXISTS admin_profiles (
    user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    department VARCHAR(255),
    permissions_level VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);
