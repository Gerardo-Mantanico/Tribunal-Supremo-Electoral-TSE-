CREATE SCHEMA IF NOT EXISTS registration;

-- Copia local de las elecciones programadas (evento EleccionProgramada).
CREATE TABLE registration.election (
    id uuid PRIMARY KEY,
    code varchar(30) NOT NULL,
    name varchar(150) NOT NULL,
    registration_deadline timestamptz NOT NULL,
    voting_start timestamptz NOT NULL,
    voting_end timestamptz NOT NULL
);

-- Padrón. table_id y center_id identifican filas del monolito: no hay llave foránea entre bases distintas.
CREATE TABLE registration.voter_registration (
    id uuid PRIMARY KEY,
    election_id uuid NOT NULL,
    citizen_cui varchar(13) NOT NULL,
    table_id uuid NOT NULL,
    table_code varchar(20) NOT NULL,
    center_id uuid NOT NULL,
    center_code varchar(20) NOT NULL,
    department_code varchar(4) NOT NULL,
    municipality_code varchar(6) NOT NULL,
    enabled_at_registration boolean NOT NULL,
    registered_at timestamptz NOT NULL,
    UNIQUE (election_id, citizen_cui)
);
