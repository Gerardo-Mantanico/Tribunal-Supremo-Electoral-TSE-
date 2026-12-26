-- Elección ya programada y con empadronamiento abierto, para demostrar la SAGA sin preparar nada.
INSERT INTO elections.election
    (id, code, name, party_deadline, candidacy_deadline, registration_deadline,
     voting_start, voting_end, state, version)
VALUES
    ('70000000-0000-0000-0000-000000000002', 'DEMO-2028', 'Elecciones Demo 2028',
     TIMESTAMPTZ '2026-11-30T23:59:59Z', TIMESTAMPTZ '2026-12-10T23:59:59Z', TIMESTAMPTZ '2027-12-31T23:59:59Z',
     TIMESTAMPTZ '2028-01-16T12:00:00Z', TIMESTAMPTZ '2028-01-16T22:00:00Z', 'PROGRAMADA', 1);
