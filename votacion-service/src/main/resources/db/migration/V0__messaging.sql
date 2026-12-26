CREATE SCHEMA IF NOT EXISTS messaging;

-- Eventos por publicar: se insertan en la misma transacción que el cambio de negocio.
CREATE TABLE messaging.outbox_event (
    seq bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id uuid NOT NULL UNIQUE,
    type varchar(60) NOT NULL,
    version int NOT NULL CHECK (version >= 1),
    routing_key varchar(100) NOT NULL,
    payload text NOT NULL,
    trace_id varchar(64) NOT NULL,
    occurred_at timestamptz NOT NULL,
    published_at timestamptz,
    attempts int NOT NULL DEFAULT 0,
    last_error varchar(500)
);

CREATE INDEX ix_outbox_pending ON messaging.outbox_event (seq) WHERE published_at IS NULL;

-- Eventos ya aplicados: hace idempotentes a los consumidores.
CREATE TABLE messaging.processed_event (
    event_id uuid PRIMARY KEY,
    type varchar(60) NOT NULL,
    processed_at timestamptz NOT NULL DEFAULT now()
);
