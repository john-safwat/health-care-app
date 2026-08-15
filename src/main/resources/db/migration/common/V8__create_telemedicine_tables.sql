-- V8__create_telemedicine_tables.sql
-- Create telemedicine sessions and consultation messages tables

CREATE TABLE IF NOT EXISTS telemedicine_sessions (
    id UUID PRIMARY KEY,
    reservation_id UUID UNIQUE NOT NULL REFERENCES reservations(id) ON DELETE CASCADE,
    doctor_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    patient_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    room_id VARCHAR(100) UNIQUE NOT NULL,
    session_status VARCHAR(30) NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE,
    ended_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_by VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE,
    updated_by VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_telemed_patient
    ON telemedicine_sessions (patient_id, session_status);

CREATE INDEX IF NOT EXISTS idx_telemed_doctor
    ON telemedicine_sessions (doctor_id, session_status);

CREATE TABLE IF NOT EXISTS telemedicine_messages (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL REFERENCES telemedicine_sessions(id) ON DELETE CASCADE,
    sender_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    content TEXT NOT NULL,
    attachment_url VARCHAR(500),
    sent_at TIMESTAMP WITH TIME ZONE NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_telemed_messages_session
    ON telemedicine_messages (session_id, sent_at ASC);
