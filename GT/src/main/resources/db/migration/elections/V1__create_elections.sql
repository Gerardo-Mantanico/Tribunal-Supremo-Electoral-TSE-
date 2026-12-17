CREATE SCHEMA IF NOT EXISTS elections;

CREATE TABLE elections.election (
    id uuid PRIMARY KEY,
    code varchar(30) NOT NULL UNIQUE,
    name varchar(150) NOT NULL,
    party_deadline timestamptz NOT NULL,
    candidacy_deadline timestamptz NOT NULL,
    registration_deadline timestamptz NOT NULL,
    voting_start timestamptz NOT NULL,
    voting_end timestamptz NOT NULL,
    state varchar(14) NOT NULL CHECK (state IN ('CONFIGURACION', 'PROGRAMADA', 'ABIERTA', 'CERRADA', 'PUBLICADA')),
    version bigint NOT NULL DEFAULT 0,
    CONSTRAINT ck_election_deadlines CHECK (
        party_deadline < candidacy_deadline
        AND candidacy_deadline < registration_deadline
        AND registration_deadline <= voting_start
        AND voting_start < voting_end
    )
);

CREATE UNIQUE INDEX uq_single_active_election
    ON elections.election ((true)) WHERE state <> 'PUBLICADA';
