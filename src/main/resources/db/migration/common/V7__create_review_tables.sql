-- V7__create_review_tables.sql
-- Create reviews table for verified patient ratings and reviews

CREATE TABLE IF NOT EXISTS reviews (
    id UUID PRIMARY KEY,
    reservation_id UUID UNIQUE REFERENCES reservations(id) ON DELETE SET NULL,
    patient_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    doctor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    clinic_id UUID REFERENCES clinics(id) ON DELETE SET NULL,
    rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment TEXT,
    is_anonymous BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE,
    updated_by VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_reviews_doctor
    ON reviews (doctor_id, rating, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_reviews_clinic
    ON reviews (clinic_id, rating, created_at DESC);
