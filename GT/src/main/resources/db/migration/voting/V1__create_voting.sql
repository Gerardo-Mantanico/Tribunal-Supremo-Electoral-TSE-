CREATE SCHEMA IF NOT EXISTS voting;

CREATE TABLE voting.participation (
    election_id uuid NOT NULL,
    citizen_cui varchar(13) NOT NULL,
    table_id uuid NOT NULL,
    voted_on date NOT NULL,
    PRIMARY KEY (election_id, citizen_cui)
);

CREATE TABLE voting.ballot (
    id uuid PRIMARY KEY,
    election_id uuid NOT NULL,
    municipality_code varchar(6) NOT NULL
);

CREATE INDEX ix_ballot_scope ON voting.ballot (election_id, municipality_code);

CREATE TABLE voting.selection (
    ballot_id uuid NOT NULL REFERENCES voting.ballot(id),
    position varchar(10) NOT NULL,
    candidacy_id uuid,
    blank boolean NOT NULL DEFAULT false,
    PRIMARY KEY (ballot_id, position),
    CHECK ((blank AND candidacy_id IS NULL) OR (NOT blank AND candidacy_id IS NOT NULL))
);

CREATE INDEX ix_selection_cand ON voting.selection (candidacy_id);
