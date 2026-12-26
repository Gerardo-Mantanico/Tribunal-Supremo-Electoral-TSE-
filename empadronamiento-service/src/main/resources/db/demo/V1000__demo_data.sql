INSERT INTO registration.election (id, code, name, registration_deadline, voting_start, voting_end)
VALUES
    ('70000000-0000-0000-0000-000000000001', 'DEMO-2026', 'Elecciones Generales Demo',
     TIMESTAMPTZ '2026-10-31T23:59:59Z', TIMESTAMPTZ '2026-11-15T12:00:00Z', TIMESTAMPTZ '2026-11-15T22:00:00Z'),
    ('70000000-0000-0000-0000-000000000002', 'DEMO-2028', 'Elecciones Demo 2028',
     TIMESTAMPTZ '2027-12-31T23:59:59Z', TIMESTAMPTZ '2028-01-16T12:00:00Z', TIMESTAMPTZ '2028-01-16T22:00:00Z');

INSERT INTO registration.voter_registration
    (id, election_id, citizen_cui, table_id, table_code, center_id, center_code, department_code,
     municipality_code, enabled_at_registration, registered_at)
SELECT gen_random_uuid(),
       '70000000-0000-0000-0000-000000000001'::uuid,
       '20000000000' || lpad(t.i::text, 2, '0'),
       ('50000000-0000-0000-0000-' || lpad(t.table_idx::text, 12, '0'))::uuid,
       'T' || lpad(t.table_idx::text, 2, '0'),
       ('60000000-0000-0000-0000-' || lpad(((t.table_idx + 1) / 2)::text, 12, '0'))::uuid,
       'C' || lpad(((t.table_idx + 1) / 2)::text, 2, '0'),
       CASE WHEN t.table_idx <= 8 THEN '01' ELSE '02' END,
       CASE WHEN t.table_idx <= 4 THEN '0101'
            WHEN t.table_idx <= 8 THEN '0102'
            ELSE '0201' END,
       true,
       TIMESTAMPTZ '2026-10-20T12:00:00Z'
FROM (
    SELECT i,
           CASE WHEN i <= 20 THEN ((i - 1) % 4) + 1
                WHEN i <= 35 THEN 5 + ((i - 21) % 4)
                ELSE 9 + ((i - 36) % 4) END AS table_idx
    FROM generate_series(1, 50) AS s(i)
) AS t;
