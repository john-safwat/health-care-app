-- V1: user + user_roles tables for the AppUser entity (auth feature).
--
-- "user" is a PostgreSQL reserved word: it must be quoted. (Hibernate's own
-- auto-DDL emits it unquoted, which is why the table could never be created
-- by create-drop/update — Flyway fixes that.)
--
-- Column names/types mirror exactly what Hibernate's physical-naming strategy
-- generates for AppUser (extends BaseEntity), so ddl-auto=validate stays green.

CREATE TABLE "user" (
    id         uuid         NOT NULL,
    email      varchar(255) UNIQUE,
    password   varchar(255),
    name       varchar(255),
    phone      varchar(255) UNIQUE,
    created_at timestamptz  NOT NULL,
    created_by varchar(255) NOT NULL,
    updated_at timestamptz  NOT NULL,
    updated_by varchar(255),
    PRIMARY KEY (id)
);

CREATE TABLE user_roles (
    user_id uuid         NOT NULL,
    role    varchar(255) NOT NULL,
    PRIMARY KEY (user_id, role),
    CONSTRAINT fk_user_roles_user
        FOREIGN KEY (user_id) REFERENCES "user" (id),
    CONSTRAINT user_roles_role_check
        CHECK (role IN ('PATIENT', 'DOCTOR', 'CLINIC_ADMIN', 'ADMIN'))
);
