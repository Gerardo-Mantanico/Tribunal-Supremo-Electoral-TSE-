-- Ejecuciones de la SAGA. El id es también el de la reserva en el monolito y el de la inscripción.
CREATE TABLE registration.saga (
    id uuid PRIMARY KEY,
    election_id uuid NOT NULL,
    citizen_cui varchar(13) NOT NULL,
    state varchar(20) NOT NULL CHECK (state IN ('INICIADA', 'RESERVANDO', 'LUGAR_RESERVADO', 'COMPLETADA',
                                                'COMPENSANDO', 'COMPENSADA', 'FALLIDA')),
    email varchar(254),
    municipality_code varchar(6),
    table_id uuid,
    table_code varchar(20),
    center_id uuid,
    center_code varchar(20),
    department_code varchar(4),
    failure_code varchar(30),
    failure_reason varchar(500),
    steps jsonb NOT NULL,
    started_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    version bigint NOT NULL
);

-- Un ciudadano solo puede tener una ejecución en curso por elección.
CREATE UNIQUE INDEX uq_active_saga ON registration.saga (election_id, citizen_cui)
    WHERE state NOT IN ('COMPLETADA', 'COMPENSADA', 'FALLIDA');
CREATE INDEX ix_saga_stalled ON registration.saga (updated_at)
    WHERE state NOT IN ('COMPLETADA', 'COMPENSADA', 'FALLIDA');
CREATE INDEX ix_saga_recent ON registration.saga (started_at DESC, id);
