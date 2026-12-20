INSERT INTO registration.table_slot
    (table_id, election_id, center_id, center_code, table_code, department_code,
     municipality_code, capacity, occupied)
SELECT ('50000000-0000-0000-0000-' || lpad(n::text, 12, '0'))::uuid,
       '70000000-0000-0000-0000-000000000001'::uuid,
       ('60000000-0000-0000-0000-' || lpad((((n - 1) / 2) + 1)::text, 12, '0'))::uuid,
       'C' || lpad((((n - 1) / 2) + 1)::text, 2, '0'),
       'T' || lpad(n::text, 2, '0'),
       CASE WHEN n <= 8 THEN '01' ELSE '02' END,
       CASE WHEN n <= 4 THEN '0101' WHEN n <= 8 THEN '0102' ELSE '0201' END,
       300,
       CASE WHEN n <= 4 THEN 5
            WHEN n IN (5, 6, 7) THEN 4
            WHEN n = 8 THEN 3
            WHEN n IN (9, 10, 11) THEN 4
            ELSE 3 END
FROM generate_series(1, 12) AS s(n);

INSERT INTO registration.voter_registration
    (id, election_id, citizen_cui, table_id, center_id, department_code,
     municipality_code, enabled_at_registration, registered_at)
SELECT gen_random_uuid(),
       '70000000-0000-0000-0000-000000000001'::uuid,
       '20000000000' || lpad(t.i::text, 2, '0'),
       ('50000000-0000-0000-0000-' || lpad(t.table_idx::text, 12, '0'))::uuid,
       ('60000000-0000-0000-0000-' || lpad(((t.table_idx + 1) / 2)::text, 12, '0'))::uuid,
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
