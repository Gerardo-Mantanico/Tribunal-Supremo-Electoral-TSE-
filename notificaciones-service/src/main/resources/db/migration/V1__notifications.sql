CREATE SCHEMA IF NOT EXISTS notifications;

CREATE TABLE notifications.notification (
    id uuid PRIMARY KEY,
    -- Evento que lo originó: un duplicado no genera otro aviso. Nulo solo en avisos heredados del Proyecto 1.
    event_id uuid UNIQUE,
    recipient varchar(254) NOT NULL,
    process varchar(30) NOT NULL CHECK (process IN ('PARTIDO', 'CANDIDATURA', 'EMPADRONAMIENTO')),
    process_ref uuid,
    subject varchar(200) NOT NULL,
    body text NOT NULL,
    reason varchar(500),
    status varchar(10) NOT NULL CHECK (status IN ('PENDIENTE', 'ENVIADA', 'FALLIDA')),
    attempts int NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    error varchar(500),
    trace_id varchar(64),
    created_at timestamptz NOT NULL,
    next_attempt_at timestamptz,
    sent_at timestamptz,
    CHECK (status <> 'PENDIENTE' OR next_attempt_at IS NOT NULL)
);

CREATE INDEX ix_notification_due ON notifications.notification (next_attempt_at) WHERE status = 'PENDIENTE';
CREATE INDEX ix_notification_recent ON notifications.notification (created_at DESC, id);
