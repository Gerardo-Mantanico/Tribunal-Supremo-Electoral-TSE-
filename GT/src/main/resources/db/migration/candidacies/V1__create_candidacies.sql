CREATE SCHEMA IF NOT EXISTS candidacies;

CREATE TABLE candidacies.candidacy (
    id uuid PRIMARY KEY,
    election_id uuid NOT NULL,
    party_id uuid NOT NULL,
    candidate_cui varchar(13) NOT NULL,
    candidate_name varchar(160) NOT NULL,
    position varchar(10) NOT NULL CHECK (position IN ('PRESIDENCIA', 'ALCALDIA')),
    municipality_code varchar(6),
    photo_file_id uuid NOT NULL,
    legal_doc_file_id uuid NOT NULL,
    status varchar(10) NOT NULL CHECK (status IN ('PENDIENTE', 'OBSERVADO', 'RECHAZADO', 'APROBADO')),
    version bigint NOT NULL DEFAULT 0,
    created_at timestamptz NOT NULL,
    CONSTRAINT ck_candidacy_municipality CHECK (
        (position = 'ALCALDIA' AND municipality_code IS NOT NULL)
        OR (position = 'PRESIDENCIA' AND municipality_code IS NULL)
    )
);

CREATE UNIQUE INDEX uq_cand_person ON candidacies.candidacy (election_id, candidate_cui) WHERE status <> 'RECHAZADO';
CREATE UNIQUE INDEX uq_cand_pres ON candidacies.candidacy (election_id, party_id) WHERE position = 'PRESIDENCIA' AND status <> 'RECHAZADO';
CREATE UNIQUE INDEX uq_cand_alc ON candidacies.candidacy (election_id, party_id, municipality_code) WHERE position = 'ALCALDIA' AND status <> 'RECHAZADO';

CREATE TABLE candidacies.candidacy_review (
    id uuid PRIMARY KEY,
    candidacy_id uuid NOT NULL REFERENCES candidacies.candidacy(id),
    from_status varchar(10),
    to_status varchar(10) NOT NULL,
    reason varchar(500),
    actor varchar(40) NOT NULL,
    at timestamptz NOT NULL
);

CREATE TABLE candidacies.ballot_entry (
    election_id uuid NOT NULL,
    candidacy_id uuid NOT NULL,
    position varchar(10) NOT NULL CHECK (position IN ('PRESIDENCIA', 'ALCALDIA')),
    municipality_code varchar(6),
    candidate_name varchar(160) NOT NULL,
    party_name varchar(100) NOT NULL,
    party_acronym varchar(10) NOT NULL,
    photo_file_id uuid NOT NULL,
    PRIMARY KEY (election_id, candidacy_id)
);
