CREATE SCHEMA IF NOT EXISTS registration;

CREATE TABLE registration.table_slot (
    table_id uuid PRIMARY KEY,
    election_id uuid NOT NULL,
    center_id uuid NOT NULL,
    center_code varchar(20) NOT NULL,
    table_code varchar(20) NOT NULL,
    department_code varchar(4) NOT NULL,
    municipality_code varchar(6) NOT NULL,
    capacity int NOT NULL CHECK (capacity > 0),
    occupied int NOT NULL DEFAULT 0,
    CHECK (occupied >= 0 AND occupied <= capacity)
);

CREATE INDEX ix_slot_muni ON registration.table_slot (election_id, municipality_code, center_code, table_code);

CREATE TABLE registration.voter_registration (
    id uuid PRIMARY KEY,
    election_id uuid NOT NULL,
    citizen_cui varchar(13) NOT NULL,
    table_id uuid NOT NULL,
    center_id uuid NOT NULL,
    department_code varchar(4) NOT NULL,
    municipality_code varchar(6) NOT NULL,
    enabled_at_registration boolean NOT NULL,
    registered_at timestamptz NOT NULL,
    UNIQUE (election_id, citizen_cui)
);
