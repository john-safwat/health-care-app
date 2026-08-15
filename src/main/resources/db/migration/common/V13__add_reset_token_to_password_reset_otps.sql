-- V13__add_reset_token_to_password_reset_otps.sql
-- Extends the OTP row to also carry the post-verification reset token, so one
-- row models the whole "forgot password session" (OTP issued -> OTP verified
-- -> token consumed) instead of a second table.

ALTER TABLE password_reset_otps ADD COLUMN verified BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE password_reset_otps ADD COLUMN reset_token_hash VARCHAR(64);
ALTER TABLE password_reset_otps ADD COLUMN reset_token_expires_at TIMESTAMP WITH TIME ZONE;

CREATE INDEX IF NOT EXISTS idx_password_reset_otps_reset_token
    ON password_reset_otps (reset_token_hash);
