-- La ocupación de las mesas deja el módulo de padrón (que ahora es otro servicio) y queda con las mesas.
CREATE TABLE venues.table_occupancy (
    table_id uuid PRIMARY KEY,
    election_id uuid NOT NULL,
    center_id uuid NOT NULL,
    center_code varchar(20) NOT NULL,
    table_code varchar(20) NOT NULL,
    department_code varchar(4) NOT NULL,
    municipality_code varchar(6) NOT NULL,
    capacity int NOT NULL CHECK (capacity > 0),
    occupied int NOT NULL DEFAULT 0,
    CHECK (occupied >= 0 AND occupied <= capacity)
);

CREATE INDEX ix_occupancy_muni
    ON venues.table_occupancy (election_id, municipality_code, center_code, table_code);

-- Reservas identificadas por la SAGA que las pide. LIBERADA sin mesa = liberación que llegó antes que la reserva.
CREATE TABLE venues.seat_reservation (
    id uuid PRIMARY KEY,
    election_id uuid,
    municipality_code varchar(6),
    table_id uuid REFERENCES venues.table_occupancy (table_id),
    status varchar(10) NOT NULL CHECK (status IN ('RESERVADA', 'LIBERADA')),
    reserved_at timestamptz,
    released_at timestamptz,
    CHECK (status = 'LIBERADA' OR (table_id IS NOT NULL AND election_id IS NOT NULL AND reserved_at IS NOT NULL))
);

CREATE INDEX ix_reservation_table ON venues.seat_reservation (table_id) WHERE status = 'RESERVADA';

-- Base que viene del Proyecto 1: conserva la ocupación ya registrada. El esquema viejo no se borra aquí.
DO $$
BEGIN
    IF to_regclass('registration.table_slot') IS NOT NULL THEN
        INSERT INTO venues.table_occupancy
            (table_id, election_id, center_id, center_code, table_code, department_code, municipality_code,
             capacity, occupied)
        SELECT table_id, election_id, center_id, center_code, table_code, department_code, municipality_code,
               capacity, occupied
        FROM registration.table_slot;
    END IF;
END $$;
