INSERT INTO identity.account (id, login, cui, email, password_hash, role, created_at)
VALUES
    ('90000000-0000-0000-0000-000000000001', 'admin', NULL, 'admin@demo.tse.gt',
     '$2a$10$RK4ivj2dTD8tB1RIYlteN.uzlDTgvMYTrd9hiRQ3GIabeL75Pua36', 'ADMIN',
     TIMESTAMPTZ '2026-09-01T10:00:00Z'),
    ('90000000-0000-0000-0000-000000000002', 'reviewer', NULL, 'reviewer@demo.tse.gt',
     '$2a$10$RK4ivj2dTD8tB1RIYlteN.uzlDTgvMYTrd9hiRQ3GIabeL75Pua36', 'REVIEWER',
     TIMESTAMPTZ '2026-09-01T10:00:00Z');

INSERT INTO identity.account (id, login, cui, email, password_hash, role, created_at)
SELECT gen_random_uuid(),
       '20000000000' || lpad(i::text, 2, '0'),
       '20000000000' || lpad(i::text, 2, '0'),
       'citizen' || lpad(i::text, 2, '0') || '@demo.tse.gt',
       '$2a$10$RK4ivj2dTD8tB1RIYlteN.uzlDTgvMYTrd9hiRQ3GIabeL75Pua36',
       'CITIZEN',
       TIMESTAMPTZ '2026-09-01T12:00:00Z'
FROM generate_series(1, 50) AS s(i);
