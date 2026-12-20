INSERT INTO voting.participation (election_id, citizen_cui, table_id, voted_on)
SELECT '70000000-0000-0000-0000-000000000001'::uuid,
       '20000000000' || lpad(t.i::text, 2, '0'),
       ('50000000-0000-0000-0000-' || lpad(t.table_idx::text, 12, '0'))::uuid,
       DATE '2026-11-15'
FROM (
    SELECT i,
           CASE WHEN i <= 20 THEN ((i - 1) % 4) + 1
                WHEN i <= 30 THEN 5 + ((i - 21) % 4)
                ELSE 9 END AS table_idx
    FROM generate_series(1, 30) AS s(i)
) AS t;

INSERT INTO voting.ballot (id, election_id, municipality_code)
SELECT md5('ballot-' || i)::uuid,
       '70000000-0000-0000-0000-000000000001'::uuid,
       CASE WHEN i <= 12 THEN '0101' WHEN i <= 21 THEN '0102' ELSE '0201' END
FROM generate_series(1, 30) AS s(i);

INSERT INTO voting.selection (ballot_id, position, candidacy_id, blank)
SELECT md5('ballot-' || i)::uuid,
       'PRESIDENCIA',
       CASE WHEN i <= 10 THEN '20000000-0000-0000-0000-000000000001'::uuid
            WHEN i <= 18 THEN '20000000-0000-0000-0000-000000000002'::uuid
            WHEN i <= 25 THEN '20000000-0000-0000-0000-000000000003'::uuid
            ELSE NULL END,
       i > 25
FROM generate_series(1, 30) AS s(i);

INSERT INTO voting.selection (ballot_id, position, candidacy_id, blank)
SELECT md5('ballot-' || i)::uuid,
       'ALCALDIA',
       CASE
           WHEN i BETWEEN 1 AND 5 THEN '30000000-0000-0000-0000-000000000001'::uuid
           WHEN i BETWEEN 6 AND 9 THEN '30000000-0000-0000-0000-000000000004'::uuid
           WHEN i BETWEEN 10 AND 11 THEN '30000000-0000-0000-0000-000000000007'::uuid
           WHEN i BETWEEN 13 AND 16 THEN '30000000-0000-0000-0000-000000000002'::uuid
           WHEN i BETWEEN 17 AND 18 THEN '30000000-0000-0000-0000-000000000005'::uuid
           WHEN i BETWEEN 19 AND 20 THEN '30000000-0000-0000-0000-000000000008'::uuid
           WHEN i BETWEEN 22 AND 23 THEN '30000000-0000-0000-0000-000000000003'::uuid
           WHEN i BETWEEN 24 AND 26 THEN '30000000-0000-0000-0000-000000000006'::uuid
           WHEN i = 27 THEN '30000000-0000-0000-0000-000000000009'::uuid
           ELSE NULL END,
       i IN (12, 21) OR i BETWEEN 28 AND 30
FROM generate_series(1, 30) AS s(i);
