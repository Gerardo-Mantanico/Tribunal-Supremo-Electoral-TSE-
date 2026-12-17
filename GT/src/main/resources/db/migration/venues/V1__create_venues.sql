CREATE SCHEMA IF NOT EXISTS venues;

CREATE TABLE venues.center (
    id uuid PRIMARY KEY,
    election_id uuid NOT NULL,
    code varchar(20) NOT NULL,
    name varchar(150) NOT NULL,
    address varchar(250) NOT NULL,
    department_code varchar(4) NOT NULL,
    municipality_code varchar(6) NOT NULL,
    UNIQUE (election_id, code)
);

CREATE TABLE venues.voting_table (
    id uuid PRIMARY KEY,
    center_id uuid NOT NULL REFERENCES venues.center(id) ON DELETE CASCADE,
    code varchar(20) NOT NULL,
    capacity int NOT NULL CHECK (capacity > 0),
    UNIQUE (center_id, code)
);

CREATE INDEX ix_center_muni ON venues.center (election_id, municipality_code);
