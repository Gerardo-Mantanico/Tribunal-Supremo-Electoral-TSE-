INSERT INTO elections.election
    (id, code, name, party_deadline, candidacy_deadline, registration_deadline,
     voting_start, voting_end, state, version)
VALUES
    ('70000000-0000-0000-0000-000000000001', 'DEMO-2026', 'Elecciones Generales Demo',
     TIMESTAMPTZ '2026-10-01T23:59:59Z',
     TIMESTAMPTZ '2026-10-15T23:59:59Z',
     TIMESTAMPTZ '2026-10-31T23:59:59Z',
     TIMESTAMPTZ '2026-11-15T12:00:00Z',
     TIMESTAMPTZ '2026-11-15T22:00:00Z',
     'PUBLICADA', 0);
