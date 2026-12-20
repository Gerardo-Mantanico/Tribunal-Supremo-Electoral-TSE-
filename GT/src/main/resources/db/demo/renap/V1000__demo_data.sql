INSERT INTO renap.department (code, name, synced_at)
VALUES
    ('01', 'Guatemala', TIMESTAMPTZ '2026-09-01T10:00:00Z'),
    ('02', 'El Progreso', TIMESTAMPTZ '2026-09-01T10:00:00Z')
ON CONFLICT (code) DO NOTHING;

INSERT INTO renap.municipality (code, name, department_code, synced_at)
VALUES
    ('0101', 'Guatemala', '01', TIMESTAMPTZ '2026-09-01T10:00:00Z'),
    ('0102', 'Mixco', '01', TIMESTAMPTZ '2026-09-01T10:00:00Z'),
    ('0201', 'Guastatoya', '02', TIMESTAMPTZ '2026-09-01T10:00:00Z')
ON CONFLICT (code) DO NOTHING;
