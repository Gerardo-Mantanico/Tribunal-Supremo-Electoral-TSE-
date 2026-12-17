CREATE SCHEMA IF NOT EXISTS parties;

CREATE TABLE parties.party (
    id uuid PRIMARY KEY,
    election_id uuid NOT NULL,
    name varchar(100) NOT NULL,
    acronym varchar(10) NOT NULL,
    phone char(8) NOT NULL CHECK (phone ~ '^[0-9]{8}$'),
    logo_file_id uuid NOT NULL,
    document_file_id uuid NOT NULL,
    representative_cui varchar(13) NOT NULL,
    status varchar(10) NOT NULL CHECK (status IN ('PENDIENTE', 'OBSERVADO', 'RECHAZADO', 'APROBADO')),
    version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL
);

CREATE UNIQUE INDEX uq_party_name ON parties.party (election_id, lower(btrim(name))) WHERE status <> 'RECHAZADO';
CREATE UNIQUE INDEX uq_party_acronym ON parties.party (election_id, lower(btrim(acronym))) WHERE status <> 'RECHAZADO';
CREATE UNIQUE INDEX uq_party_repr ON parties.party (election_id, representative_cui) WHERE status <> 'RECHAZADO';

CREATE TABLE parties.party_review (
    id uuid PRIMARY KEY,
    party_id uuid NOT NULL REFERENCES parties.party(id),
    from_status varchar(10),
    to_status varchar(10) NOT NULL,
    reason varchar(500),
    actor varchar(40) NOT NULL,
    at timestamptz NOT NULL
);
