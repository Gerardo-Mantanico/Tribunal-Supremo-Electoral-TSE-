INSERT INTO venues.center
    (id, election_id, code, name, address, department_code, municipality_code)
VALUES
    ('60000000-0000-0000-0000-000000000001', '70000000-0000-0000-0000-000000000001', 'C01',
     'Centro Demo 01', '1a Avenida Zona 1', '01', '0101'),
    ('60000000-0000-0000-0000-000000000002', '70000000-0000-0000-0000-000000000001', 'C02',
     'Centro Demo 02', '2a Avenida Zona 2', '01', '0101'),
    ('60000000-0000-0000-0000-000000000003', '70000000-0000-0000-0000-000000000001', 'C03',
     'Centro Demo 03', '3a Avenida Mixco', '01', '0102'),
    ('60000000-0000-0000-0000-000000000004', '70000000-0000-0000-0000-000000000001', 'C04',
     'Centro Demo 04', '4a Avenida Mixco', '01', '0102'),
    ('60000000-0000-0000-0000-000000000005', '70000000-0000-0000-0000-000000000001', 'C05',
     'Centro Demo 05', '5a Avenida Guastatoya', '02', '0201'),
    ('60000000-0000-0000-0000-000000000006', '70000000-0000-0000-0000-000000000001', 'C06',
     'Centro Demo 06', '6a Avenida Guastatoya', '02', '0201');

INSERT INTO venues.voting_table (id, center_id, code, capacity)
SELECT ('50000000-0000-0000-0000-' || lpad(n::text, 12, '0'))::uuid,
       ('60000000-0000-0000-0000-' || lpad((((n - 1) / 2) + 1)::text, 12, '0'))::uuid,
       'T' || lpad(n::text, 2, '0'),
       300
FROM generate_series(1, 12) AS s(n);
