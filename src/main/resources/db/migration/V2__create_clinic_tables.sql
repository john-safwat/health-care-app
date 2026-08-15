-- V2__create_clinic_tables.sql
-- Create clinics, affiliations, and link clinic_admin_profiles to clinics

CREATE TABLE IF NOT EXISTS clinics (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    street VARCHAR(255),
    city VARCHAR(255),
    state VARCHAR(255),
    postal_code VARCHAR(50),
    country VARCHAR(100),
    lat NUMERIC(10, 7),
    lng NUMERIC(10, 7),
    phone VARCHAR(50),
    rating_avg NUMERIC(3, 2) NOT NULL DEFAULT 0.0,
    approval_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    timezone VARCHAR(100) NOT NULL DEFAULT 'UTC',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE,
    updated_by VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS clinic_facilities (
    clinic_id UUID NOT NULL REFERENCES clinics(id) ON DELETE CASCADE,
    facility VARCHAR(255) NOT NULL,
    PRIMARY KEY (clinic_id, facility)
);

CREATE TABLE IF NOT EXISTS clinic_photos (
    clinic_id UUID NOT NULL REFERENCES clinics(id) ON DELETE CASCADE,
    photo_url VARCHAR(1000) NOT NULL
);

CREATE TABLE IF NOT EXISTS clinic_specialties (
    clinic_id UUID NOT NULL REFERENCES clinics(id) ON DELETE CASCADE,
    specialties VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS clinic_working_hours (
    clinic_id UUID NOT NULL REFERENCES clinics(id) ON DELETE CASCADE,
    day_of_week VARCHAR(20) NOT NULL,
    open_time TIME NOT NULL,
    close_time TIME NOT NULL
);

CREATE TABLE IF NOT EXISTS doctor_clinic_affiliations (
    id UUID PRIMARY KEY,
    doctor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    clinic_id UUID NOT NULL REFERENCES clinics(id) ON DELETE CASCADE,
    status VARCHAR(20) NOT NULL,
    invited_at TIMESTAMP WITH TIME ZONE NOT NULL,
    responded_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT uk_doctor_clinic UNIQUE (doctor_id, clinic_id)
);

ALTER TABLE clinic_admin_profiles
    ADD CONSTRAINT fk_clinic_admin_clinic
    FOREIGN KEY (clinic_id) REFERENCES clinics(id) ON DELETE SET NULL;
