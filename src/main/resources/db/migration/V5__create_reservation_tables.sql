-- V5__create_reservation_tables.sql
-- Create reservations table for patient appointment booking

CREATE TABLE IF NOT EXISTS reservations (
    id UUID PRIMARY KEY,
    patient_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    dependent_id UUID REFERENCES patient_dependents(id) ON DELETE SET NULL,
    doctor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    clinic_id UUID REFERENCES clinics(id) ON DELETE SET NULL,
    reservation_type VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    appointment_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    price NUMERIC(10, 2) NOT NULL,
    notes TEXT,
    cancellation_reason VARCHAR(500),
    cancelled_by VARCHAR(50),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE,
    updated_by VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_reservations_doctor_slot
    ON reservations (doctor_id, appointment_date, start_time, status);
