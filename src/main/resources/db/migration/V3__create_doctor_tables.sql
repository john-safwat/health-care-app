-- V3: doctor tables for the doctor feature.
--
-- specialty        master data, seeded below (doctors search against it)
-- doctor           1-to-1 profile per DOCTOR-role account (user_id unique FK)
-- doctor_availability  weekly recurring schedule: day-of-week + start/end times
-- doctor_specialty many-to-many join between doctor and specialty
--
-- Column names/types mirror exactly what Hibernate's physical-naming strategy
-- generates for the doctor feature's entities (extends BaseEntity), so
-- ddl-auto=validate stays green. doctor.bio / doctor.certifications are text
-- (columnDefinition = "text" on the entity, same pattern as patient.medical_history).

CREATE TABLE specialty (
    id         uuid         NOT NULL,
    name       varchar(255) NOT NULL,
    created_at timestamptz  NOT NULL,
    created_by varchar(255) NOT NULL,
    updated_at timestamptz  NOT NULL,
    updated_by varchar(255),
    PRIMARY KEY (id),
    CONSTRAINT uq_specialty_name UNIQUE (name)
);

CREATE TABLE doctor (
    id                  uuid         NOT NULL,
    user_id             uuid         NOT NULL,
    bio                 text,
    certifications      text,
    years_of_experience integer,
    consultation_price  numeric(10,2),
    gender              varchar(255),
    on_leave            boolean      NOT NULL DEFAULT false,
    created_at          timestamptz  NOT NULL,
    created_by          varchar(255) NOT NULL,
    updated_at          timestamptz  NOT NULL,
    updated_by          varchar(255),
    PRIMARY KEY (id),
    CONSTRAINT uq_doctor_user UNIQUE (user_id),
    CONSTRAINT fk_doctor_user FOREIGN KEY (user_id) REFERENCES "user" (id)
);

CREATE TABLE doctor_availability (
    id         uuid         NOT NULL,
    doctor_id  uuid         NOT NULL,
    day_of_week varchar(255) NOT NULL,
    start_time time         NOT NULL,
    end_time   time         NOT NULL,
    created_at timestamptz  NOT NULL,
    created_by varchar(255) NOT NULL,
    updated_at timestamptz  NOT NULL,
    updated_by varchar(255),
    PRIMARY KEY (id),
    CONSTRAINT fk_doctor_availability_doctor FOREIGN KEY (doctor_id) REFERENCES doctor (id)
);

CREATE TABLE doctor_specialty (
    doctor_id    uuid NOT NULL,
    specialty_id uuid NOT NULL,
    PRIMARY KEY (doctor_id, specialty_id),
    CONSTRAINT fk_doctor_specialty_doctor FOREIGN KEY (doctor_id) REFERENCES doctor (id),
    CONSTRAINT fk_doctor_specialty_specialty FOREIGN KEY (specialty_id) REFERENCES specialty (id)
);

-- Indexes for the search/filter paths (CLAUDE.md §16): availability is read per
-- doctor, doctor_specialty is joined for the specialty filter in GET /v1/doctors.
CREATE INDEX idx_doctor_availability_doctor ON doctor_availability (doctor_id);
CREATE INDEX idx_doctor_specialty_specialty ON doctor_specialty (specialty_id);

-- Seed master-data specialties (deterministic ids so tests/filters can rely on them).
INSERT INTO specialty (id, name, created_at, created_by, updated_at, updated_by) VALUES
    ('11111111-1111-1111-1111-111111111101', 'Cardiology',       now(), 'System User', now(), NULL),
    ('11111111-1111-1111-1111-111111111102', 'Dermatology',      now(), 'System User', now(), NULL),
    ('11111111-1111-1111-1111-111111111103', 'Neurology',        now(), 'System User', now(), NULL),
    ('11111111-1111-1111-1111-111111111104', 'Pediatrics',       now(), 'System User', now(), NULL),
    ('11111111-1111-1111-1111-111111111105', 'Orthopedics',      now(), 'System User', now(), NULL),
    ('11111111-1111-1111-1111-111111111106', 'General Medicine', now(), 'System User', now(), NULL),
    ('11111111-1111-1111-1111-111111111107', 'Ophthalmology',    now(), 'System User', now(), NULL),
    ('11111111-1111-1111-1111-111111111108', 'Psychiatry',       now(), 'System User', now(), NULL),
    ('11111111-1111-1111-1111-111111111109', 'Dentistry',        now(), 'System User', now(), NULL),
    ('11111111-1111-1111-1111-111111111110', 'Internal Medicine', now(), 'System User', now(), NULL);
