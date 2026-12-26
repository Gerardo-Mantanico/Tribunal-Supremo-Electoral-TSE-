CREATE SCHEMA IF NOT EXISTS replica;

-- Copia local de datos de otros servicios, alimentada por eventos. No hay claves foráneas hacia el padrón porque
-- sus eventos llegan por otra cola y pueden adelantarse a los de la elección.
CREATE TABLE replica.election (
    id uuid PRIMARY KEY,
    code varchar(60) NOT NULL,
    name varchar(200) NOT NULL,
    registration_deadline timestamptz NOT NULL,
    voting_start timestamptz NOT NULL,
    voting_end timestamptz NOT NULL,
    state varchar(12) NOT NULL CHECK (state IN ('PROGRAMADA', 'ABIERTA', 'CERRADA', 'PUBLICADA')),
    opened_at timestamptz,
    closed_at timestamptz,
    CHECK (voting_start < voting_end)
);

CREATE TABLE replica.municipality (
    election_id uuid NOT NULL REFERENCES replica.election(id),
    code varchar(6) NOT NULL,
    department_code varchar(6) NOT NULL,
    PRIMARY KEY (election_id, code)
);

CREATE TABLE replica.ballot_entry (
    election_id uuid NOT NULL REFERENCES replica.election(id),
    candidacy_id uuid NOT NULL,
    position varchar(20) NOT NULL CHECK (position IN ('PRESIDENCIA', 'ALCALDIA')),
    municipality_code varchar(6),
    candidate_name varchar(200) NOT NULL,
    party_name varchar(200) NOT NULL,
    party_acronym varchar(20) NOT NULL,
    photo_file_id uuid,
    PRIMARY KEY (election_id, candidacy_id),
    CHECK ((position = 'PRESIDENCIA') = (municipality_code IS NULL))
);

CREATE TABLE replica.voter (
    election_id uuid NOT NULL,
    citizen_cui varchar(13) NOT NULL,
    table_id uuid NOT NULL,
    center_id uuid NOT NULL,
    department_code varchar(6) NOT NULL,
    municipality_code varchar(6) NOT NULL,
    registered_at timestamptz NOT NULL,
    PRIMARY KEY (election_id, citizen_cui)
);

CREATE INDEX ix_voter_scope ON replica.voter (election_id, department_code, municipality_code);
