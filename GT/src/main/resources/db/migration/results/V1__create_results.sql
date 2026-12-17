CREATE SCHEMA IF NOT EXISTS results;

CREATE TABLE results.election_result (
    election_id uuid PRIMARY KEY,
    publication_status varchar(12) NOT NULL CHECK (publication_status IN ('SIN_PUBLICAR', 'PRELIMINAR', 'DEFINITIVO')),
    tallied_at timestamptz NOT NULL,
    preliminary_published_at timestamptz,
    final_published_at timestamptz
);

CREATE TABLE results.result_line (
    id uuid PRIMARY KEY,
    election_id uuid NOT NULL REFERENCES results.election_result(election_id),
    position varchar(10) NOT NULL,
    scope varchar(12) NOT NULL CHECK (scope IN ('NACIONAL', 'DEPARTAMENTAL', 'MUNICIPAL')),
    scope_code varchar(6),
    candidacy_id uuid,
    candidate_label varchar(160),
    party_label varchar(110),
    votes int NOT NULL CHECK (votes >= 0),
    total_ballots int NOT NULL CHECK (total_ballots >= 0),
    percentage numeric(5, 2) NOT NULL CHECK (percentage >= 0 AND percentage <= 100)
);

CREATE UNIQUE INDEX uq_result_line ON results.result_line (
    election_id, position, scope, COALESCE(scope_code, ''),
    COALESCE(candidacy_id, '00000000-0000-0000-0000-000000000000'::uuid)
);
