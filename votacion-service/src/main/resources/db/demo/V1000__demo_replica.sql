-- Mismas elecciones y empadronados de demostración que el monolito y empadronamiento.
INSERT INTO replica.election
    (id, code, name, registration_deadline, voting_start, voting_end, state, opened_at, closed_at)
VALUES
    ('70000000-0000-0000-0000-000000000001', 'DEMO-2026', 'Elecciones Generales Demo',
     TIMESTAMPTZ '2026-10-31T23:59:59Z', TIMESTAMPTZ '2026-11-15T12:00:00Z', TIMESTAMPTZ '2026-11-15T22:00:00Z',
     'PUBLICADA', TIMESTAMPTZ '2026-11-15T12:00:00Z', TIMESTAMPTZ '2026-11-15T22:00:00Z'),
    ('70000000-0000-0000-0000-000000000002', 'DEMO-2028', 'Elecciones Demo 2028',
     TIMESTAMPTZ '2027-12-31T23:59:59Z', TIMESTAMPTZ '2028-01-16T12:00:00Z', TIMESTAMPTZ '2028-01-16T22:00:00Z',
     'PROGRAMADA', NULL, NULL);

INSERT INTO replica.municipality (election_id, code, department_code)
SELECT e.id, m.code, m.department
FROM replica.election e
CROSS JOIN (VALUES ('0101', '01'), ('0102', '01'), ('0201', '02')) AS m(code, department);

INSERT INTO replica.ballot_entry
    (election_id, candidacy_id, position, municipality_code, candidate_name, party_name, party_acronym, photo_file_id)
SELECT '70000000-0000-0000-0000-000000000001'::uuid,
       ('20000000-0000-0000-0000-' || lpad(p.n::text, 12, '0'))::uuid,
       'PRESIDENCIA', NULL, 'Candidato Presidencial ' || p.acronym, p.name, p.acronym,
       ('80000000-0000-0000-0000-' || lpad((11 + 2 * p.n)::text, 12, '0'))::uuid
FROM (VALUES (1, 'PAD', 'Partido Alianza Demo'), (2, 'MCD', 'Movimiento Cívico Demo'),
             (3, 'FND', 'Frente Nacional Demo')) AS p(n, acronym, name);

INSERT INTO replica.ballot_entry
    (election_id, candidacy_id, position, municipality_code, candidate_name, party_name, party_acronym, photo_file_id)
SELECT '70000000-0000-0000-0000-000000000001'::uuid,
       ('30000000-0000-0000-0000-' || lpad((3 * (p.n - 1) + m.n)::text, 12, '0'))::uuid,
       'ALCALDIA', m.code, 'Candidato Alcalde ' || m.code || ' ' || p.acronym, p.name, p.acronym,
       ('80000000-0000-0000-0000-' || lpad((17 + 2 * (3 * (p.n - 1) + m.n))::text, 12, '0'))::uuid
FROM (VALUES (1, 'PAD', 'Partido Alianza Demo'), (2, 'MCD', 'Movimiento Cívico Demo'),
             (3, 'FND', 'Frente Nacional Demo')) AS p(n, acronym, name)
CROSS JOIN (VALUES (1, '0101'), (2, '0102'), (3, '0201')) AS m(n, code);

INSERT INTO replica.ballot_entry
    (election_id, candidacy_id, position, municipality_code, candidate_name, party_name, party_acronym, photo_file_id)
VALUES
    ('70000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000021', 'PRESIDENCIA', NULL,
     'Candidato Presidencial 2028', 'Partido Alianza Demo', 'PAD', '80000000-0000-0000-0000-000000000013'),
    ('70000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000021', 'ALCALDIA', '0101',
     'Candidato Alcalde 0101 2028', 'Partido Alianza Demo', 'PAD', '80000000-0000-0000-0000-000000000013'),
    ('70000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000022', 'ALCALDIA', '0102',
     'Candidato Alcalde 0102 2028', 'Partido Alianza Demo', 'PAD', '80000000-0000-0000-0000-000000000013'),
    ('70000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000023', 'ALCALDIA', '0201',
     'Candidato Alcalde 0201 2028', 'Partido Alianza Demo', 'PAD', '80000000-0000-0000-0000-000000000013');

INSERT INTO replica.voter
    (election_id, citizen_cui, table_id, center_id, department_code, municipality_code, registered_at)
SELECT '70000000-0000-0000-0000-000000000001'::uuid,
       '20000000000' || lpad(t.i::text, 2, '0'),
       ('50000000-0000-0000-0000-' || lpad(t.idx::text, 12, '0'))::uuid,
       ('60000000-0000-0000-0000-' || lpad(((t.idx + 1) / 2)::text, 12, '0'))::uuid,
       CASE WHEN t.idx <= 8 THEN '01' ELSE '02' END,
       CASE WHEN t.idx <= 4 THEN '0101' WHEN t.idx <= 8 THEN '0102' ELSE '0201' END,
       TIMESTAMPTZ '2026-10-20T12:00:00Z'
FROM (
    SELECT i, CASE WHEN i <= 20 THEN ((i - 1) % 4) + 1
                   WHEN i <= 35 THEN 5 + ((i - 21) % 4)
                   ELSE 9 + ((i - 36) % 4) END AS idx
    FROM generate_series(1, 50) AS s(i)
) AS t;
