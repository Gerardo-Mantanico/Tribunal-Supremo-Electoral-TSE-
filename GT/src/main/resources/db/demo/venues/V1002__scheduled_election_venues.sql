-- El centro C23 (municipio 0201) tiene una sola mesa con dos lugares: sirve para agotar el cupo.
INSERT INTO venues.center (id, election_id, code, name, address, department_code, municipality_code)
VALUES
    ('60000000-0000-0000-0000-000000000021', '70000000-0000-0000-0000-000000000002', 'C21', 'Escuela Central', 'Zona 1', '01', '0101'),
    ('60000000-0000-0000-0000-000000000022', '70000000-0000-0000-0000-000000000002', 'C22', 'Escuela Norte', 'Zona 2', '01', '0102'),
    ('60000000-0000-0000-0000-000000000023', '70000000-0000-0000-0000-000000000002', 'C23', 'Escuela Oriente', 'Barrio El Centro', '02', '0201');

INSERT INTO venues.voting_table (id, center_id, code, capacity)
VALUES
    ('50000000-0000-0000-0000-000000000021', '60000000-0000-0000-0000-000000000021', 'T21', 300),
    ('50000000-0000-0000-0000-000000000022', '60000000-0000-0000-0000-000000000022', 'T22', 300),
    ('50000000-0000-0000-0000-000000000023', '60000000-0000-0000-0000-000000000023', 'T23', 2);

INSERT INTO venues.table_occupancy
    (table_id, election_id, center_id, center_code, table_code, department_code, municipality_code, capacity, occupied)
SELECT t.id, c.election_id, c.id, c.code, t.code, c.department_code, c.municipality_code, t.capacity, 0
FROM venues.voting_table t JOIN venues.center c ON c.id = t.center_id
WHERE c.election_id = '70000000-0000-0000-0000-000000000002';
