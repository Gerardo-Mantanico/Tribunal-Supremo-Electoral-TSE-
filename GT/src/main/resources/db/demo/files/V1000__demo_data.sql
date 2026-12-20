INSERT INTO files.stored_file
    (id, bucket, object_key, original_name, content_type, size_bytes, visibility,
     kind, owner_ref, uploaded_by, created_at)
SELECT ('80000000-0000-0000-0000-' || lpad(n::text, 12, '0'))::uuid,
       'demo',
       '80000000-0000-0000-0000-' || lpad(n::text, 12, '0'),
       (CASE WHEN n % 2 = 1 THEN 'file-' ELSE 'document-' END) || n ||
           (CASE WHEN n % 2 = 1 THEN '.png' ELSE '.pdf' END),
       CASE WHEN n % 2 = 1 THEN 'image/png' ELSE 'application/pdf' END,
       CASE WHEN n % 2 = 1 THEN 1024 ELSE 2048 END,
       CASE WHEN n % 2 = 1 THEN 'PUBLIC' ELSE 'PRIVATE' END,
       CASE WHEN n <= 12 THEN (CASE WHEN n % 2 = 1 THEN 'LOGO' ELSE 'PARTY_DOC' END)
            ELSE (CASE WHEN n % 2 = 1 THEN 'PHOTO' ELSE 'LEGAL_DOC' END) END,
       NULL,
       '2000000000001',
       TIMESTAMPTZ '2026-09-15T12:00:00Z'
FROM generate_series(1, 42) AS s(n);
