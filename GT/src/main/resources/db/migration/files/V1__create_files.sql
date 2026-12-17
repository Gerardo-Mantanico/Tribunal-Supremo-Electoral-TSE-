CREATE SCHEMA IF NOT EXISTS files;

CREATE TABLE files.stored_file (
    id uuid PRIMARY KEY,
    bucket varchar(60) NOT NULL,
    object_key varchar(250) NOT NULL,
    original_name varchar(200) NOT NULL,
    content_type varchar(60) NOT NULL,
    size_bytes bigint NOT NULL CHECK (size_bytes > 0),
    visibility varchar(8) NOT NULL CHECK (visibility IN ('PUBLIC', 'PRIVATE')),
    kind varchar(10) NOT NULL CHECK (kind IN ('LOGO', 'PHOTO', 'PARTY_DOC', 'LEGAL_DOC')),
    owner_ref uuid,
    uploaded_by varchar(40) NOT NULL,
    created_at timestamptz NOT NULL,
    UNIQUE (bucket, object_key)
);
