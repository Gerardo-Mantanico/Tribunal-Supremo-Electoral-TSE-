-- Ciudadanos para los casos negativos: 90 deshabilitado, 91 menor de edad, 98 RENAP no responde,
-- 99 fallo al registrar en el padrón (la SAGA se compensa).
INSERT INTO identity.account (id, login, cui, email, password_hash, role, created_at)
SELECT gen_random_uuid(), '20000000000' || i, '20000000000' || i, 'citizen' || i || '@demo.tse.gt',
       '$2a$10$RK4ivj2dTD8tB1RIYlteN.uzlDTgvMYTrd9hiRQ3GIabeL75Pua36', 'CITIZEN',
       TIMESTAMPTZ '2026-09-01T12:00:00Z'
FROM unnest(ARRAY[90, 91, 98, 99]) AS s(i);
