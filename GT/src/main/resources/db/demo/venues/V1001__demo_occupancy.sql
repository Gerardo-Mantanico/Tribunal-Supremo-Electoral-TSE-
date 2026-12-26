INSERT INTO venues.table_occupancy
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
FROM generate_series(1, 12) AS s(n)
ON CONFLICT (table_id) DO NOTHING;
