-- V10__add_partial_unique_index_on_active_reservations.sql (PostgreSQL)
-- Prevent concurrent double-booking of active appointment slots for a doctor

CREATE UNIQUE INDEX IF NOT EXISTS uk_reservations_doctor_slot_active
    ON reservations (doctor_id, appointment_date, start_time)
    WHERE status IN ('PENDING_CONFIRMATION', 'CONFIRMED');
