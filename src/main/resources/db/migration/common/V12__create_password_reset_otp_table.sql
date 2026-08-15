-- V12__create_password_reset_otp_table.sql
-- Table for storing short-lived, rate-limited, single-use password reset OTP hashes.

CREATE TABLE IF NOT EXISTS password_reset_otps (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    otp_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    attempt_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_password_reset_otps_lookup ON password_reset_otps (user_id, used, expires_at);
