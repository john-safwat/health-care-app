-- V4: Add indexes for doctor search & filtering columns (on_leave, gender, consultation_price).
--
-- Supports dynamic queries in DoctorSpecifications (GET /v1/doctors):
-- - idx_doctor_search_filters: composite index covering default on_leave filter and gender
-- - idx_doctor_consultation_price: index for minPrice / maxPrice range filters

CREATE INDEX idx_doctor_search_filters ON doctor (on_leave, gender);
CREATE INDEX idx_doctor_consultation_price ON doctor (consultation_price);
