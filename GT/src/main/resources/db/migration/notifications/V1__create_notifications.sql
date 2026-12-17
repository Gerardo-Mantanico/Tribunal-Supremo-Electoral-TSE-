CREATE SCHEMA IF NOT EXISTS notifications;

CREATE TABLE notifications.notification (
    id uuid PRIMARY KEY,
    recipient varchar(254) NOT NULL,
    process varchar(30) NOT NULL CHECK (process IN ('PARTIDO', 'CANDIDATURA', 'EMPADRONAMIENTO')),
    process_ref uuid,
    subject varchar(200) NOT NULL,
    body text NOT NULL,
    reason varchar(500),
    status varchar(10) NOT NULL CHECK (status IN ('PENDIENTE', 'ENVIADA', 'FALLIDA')),
    attempts int NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    error varchar(500),
    created_at timestamptz NOT NULL,
    sent_at timestamptz
);
