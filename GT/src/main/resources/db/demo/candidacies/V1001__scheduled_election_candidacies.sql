INSERT INTO candidacies.candidacy
    (id, election_id, party_id, candidate_cui, candidate_name, position, municipality_code,
     photo_file_id, legal_doc_file_id, status, version, created_at)
SELECT v.id::uuid, '70000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000021', v.cui, v.name, v.position, v.municipality,
       '80000000-0000-0000-0000-000000000013', '80000000-0000-0000-0000-000000000014',
       'APROBADO', 1, TIMESTAMPTZ '2026-12-05T12:00:00Z'
FROM (VALUES
    ('20000000-0000-0000-0000-000000000021', '2000000000007', 'Candidato Presidencial 2028', 'PRESIDENCIA', NULL),
    ('30000000-0000-0000-0000-000000000021', '2000000000010', 'Candidato Alcalde 0101 2028', 'ALCALDIA', '0101'),
    ('30000000-0000-0000-0000-000000000022', '2000000000011', 'Candidato Alcalde 0102 2028', 'ALCALDIA', '0102'),
    ('30000000-0000-0000-0000-000000000023', '2000000000012', 'Candidato Alcalde 0201 2028', 'ALCALDIA', '0201')
) AS v(id, cui, name, position, municipality);
