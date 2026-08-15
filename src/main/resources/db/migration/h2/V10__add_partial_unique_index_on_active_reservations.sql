-- V10__add_partial_unique_index_on_active_reservations.sql (H2)
-- Prevent concurrent double-booking of appointment slots for a doctor in H2 test environment

CREATE UNIQUE INDEX IF NOT EXISTS uk_reservations_doctor_slot_active
    ON reservations (doctor_id, appointment_date, start_time);
