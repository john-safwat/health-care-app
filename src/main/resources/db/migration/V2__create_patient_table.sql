-- V2: patient table for the Patient entity (patient feature).
--
-- One patient profile per AppUser account (1-to-1): a fresh row is created
-- automatically right after signup (AuthServiceImpl -> PatientService).
-- medical_history holds the AES-GCM ciphertext (base64, iv || ciphertext)
-- produced by patient/crypto/MedicalHistoryAttributeConverter — the column is
-- text so validation matches the entity's columnDefinition.
--
-- Column names/types mirror exactly what Hibernate's physical-naming strategy
-- generates for Patient (extends BaseEntity), so ddl-auto=validate stays green.

CREATE TABLE patient (
    id                 uuid         NOT NULL,
    user_id            uuid         NOT NULL,
    date_of_birth      date,
    gender             varchar(255),
    address            varchar(255),
    insurance_provider varchar(255),
    policy_number      varchar(255),
    medical_history    text,
    created_at         timestamptz  NOT NULL,
    created_by         varchar(255) NOT NULL,
    updated_at         timestamptz  NOT NULL,
    updated_by         varchar(255),
    PRIMARY KEY (id),
    CONSTRAINT uq_patient_user UNIQUE (user_id),
    CONSTRAINT fk_patient_user
        FOREIGN KEY (user_id) REFERENCES "user" (id)
);
