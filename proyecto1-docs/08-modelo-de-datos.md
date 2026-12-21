# 08 · Modelo de datos (físico, propuesto)

El sistema tiene **cuatro módulos de negocio**. Para conservar la propiedad y las tablas ya diseñadas, cada capacidad interna mantiene su esquema PostgreSQL (`identity`, `renap`, etc.); estos esquemas son espacios de persistencia internos, no módulos adicionales. Las capacidades de un mismo módulo pueden coordinarse internamente, pero nunca se crean llaves foráneas entre esquemas distintos. Las referencias entre módulos son lógicas (id/código). Instantes en `timestamptz`.

Agrupación de esquemas: `gestion` posee `elections`, `venues`, `parties`, `candidacies`; `electorado` posee `identity`, `renap`, `registration`; `voting` posee `voting`; `results` posee `results`. `files` y `notifications` son esquemas de soporte técnico bajo `platform`. Las migraciones Flyway siguen separadas por esquema/capacidad en `db/migration/<esquema>/V<n>__descripcion.sql`; `db/demo/` contiene datos de demostración.

## identity
```sql
CREATE TABLE identity.account (
  id            uuid PRIMARY KEY,
  login         varchar(40)  NOT NULL UNIQUE,  -- CUI (ciudadano) o usuario (staff)
  cui           varchar(13)  UNIQUE,           -- null para staff; una cuenta por CUI
  email         varchar(254) NOT NULL,
  password_hash varchar(100) NOT NULL,
  role          varchar(12)  NOT NULL CHECK (role IN ('ADMIN','REVIEWER','CITIZEN')),
  created_at    timestamptz  NOT NULL DEFAULT now()
);
```

## renap (caché/anticorrupción)
```sql
CREATE TABLE renap.department (code varchar(4) PRIMARY KEY, name varchar(80) NOT NULL, synced_at timestamptz NOT NULL);
CREATE TABLE renap.municipality (
  code varchar(6) PRIMARY KEY, name varchar(80) NOT NULL,
  department_code varchar(4) NOT NULL REFERENCES renap.department(code), synced_at timestamptz NOT NULL);
-- Opcional: caché corta de ciudadanos (solo datos mínimos) con TTL
CREATE TABLE renap.citizen_cache (
  cui varchar(13) PRIMARY KEY, birth_date date NOT NULL,
  municipality_code varchar(6) NOT NULL, enabled boolean NOT NULL,
  source_updated_at timestamptz NOT NULL, fetched_at timestamptz NOT NULL);
```
> Los **nombres y apellidos no se almacenan** (minimización de datos). Ver `09`.

## elections
```sql
CREATE TABLE elections.election (
  id uuid PRIMARY KEY,
  code varchar(30) NOT NULL UNIQUE,
  name varchar(150) NOT NULL,
  party_deadline        timestamptz NOT NULL,
  candidacy_deadline    timestamptz NOT NULL,
  registration_deadline timestamptz NOT NULL,
  voting_start          timestamptz NOT NULL,
  voting_end            timestamptz NOT NULL,
  state varchar(14) NOT NULL CHECK (state IN ('CONFIGURACION','PROGRAMADA','ABIERTA','CERRADA','PUBLICADA')),
  version bigint NOT NULL DEFAULT 0,
  CHECK (party_deadline < candidacy_deadline),
  CHECK (candidacy_deadline < registration_deadline),
  CHECK (registration_deadline <= voting_start),
  CHECK (voting_start < voting_end)
);
-- Solo una elección no publicada a la vez
CREATE UNIQUE INDEX uq_single_active_election ON elections.election ((true)) WHERE state <> 'PUBLICADA';
```

## venues
```sql
CREATE TABLE venues.center (
  id uuid PRIMARY KEY, election_id uuid NOT NULL,
  code varchar(20) NOT NULL, name varchar(150) NOT NULL, address varchar(250) NOT NULL,
  department_code varchar(4) NOT NULL, municipality_code varchar(6) NOT NULL,
  UNIQUE (election_id, code));
CREATE TABLE venues.voting_table (
  id uuid PRIMARY KEY, center_id uuid NOT NULL REFERENCES venues.center(id) ON DELETE CASCADE,
  code varchar(20) NOT NULL, capacity int NOT NULL CHECK (capacity > 0),
  UNIQUE (center_id, code));                                 -- v2: la ocupación vive en registration.table_slot (ver 08c, C-1)
CREATE INDEX ix_center_muni ON venues.center (election_id, municipality_code);
```
Asignación atómica (v2: sobre `registration.table_slot`, mismo esquema que el padrón; ver `08c`):
```sql
UPDATE registration.table_slot t SET occupied = occupied + 1
WHERE t.table_id = (SELECT s.table_id FROM registration.table_slot s
                    WHERE s.election_id = :e AND s.municipality_code = :m AND s.occupied < s.capacity
                    ORDER BY s.center_code, s.table_code FOR UPDATE SKIP LOCKED LIMIT 1)
  AND t.occupied < t.capacity
RETURNING t.table_id;
```

## parties
```sql
CREATE TABLE parties.party (
  id uuid PRIMARY KEY, election_id uuid NOT NULL,
  name varchar(100) NOT NULL, acronym varchar(10) NOT NULL, phone char(8) NOT NULL CHECK (phone ~ '^[0-9]{8}$'),
  logo_file_id uuid NOT NULL, document_file_id uuid NOT NULL,
  representative_cui varchar(13) NOT NULL,
  status varchar(10) NOT NULL CHECK (status IN ('PENDIENTE','OBSERVADO','RECHAZADO','APROBADO')),
  version bigint NOT NULL DEFAULT 0, created_at timestamptz NOT NULL);
-- Unicidad entre partidos ACTIVOS (≠ RECHAZADO), sin mayúsculas ni espacios extremos
CREATE UNIQUE INDEX uq_party_name    ON parties.party (election_id, lower(btrim(name)))    WHERE status <> 'RECHAZADO';
CREATE UNIQUE INDEX uq_party_acronym ON parties.party (election_id, lower(btrim(acronym))) WHERE status <> 'RECHAZADO';
CREATE UNIQUE INDEX uq_party_repr    ON parties.party (election_id, representative_cui)    WHERE status <> 'RECHAZADO';
CREATE TABLE parties.party_review (
  id uuid PRIMARY KEY, party_id uuid NOT NULL REFERENCES parties.party(id),
  from_status varchar(10), to_status varchar(10) NOT NULL, reason varchar(500),
  actor varchar(40) NOT NULL, at timestamptz NOT NULL);
```

## candidacies
```sql
CREATE TABLE candidacies.candidacy (
  id uuid PRIMARY KEY, election_id uuid NOT NULL, party_id uuid NOT NULL,
  candidate_cui varchar(13) NOT NULL,
  position varchar(10) NOT NULL CHECK (position IN ('PRESIDENCIA','ALCALDIA')),
  municipality_code varchar(6),
  photo_file_id uuid NOT NULL, legal_doc_file_id uuid NOT NULL,
  status varchar(10) NOT NULL CHECK (status IN ('PENDIENTE','OBSERVADO','RECHAZADO','APROBADO')),
  version bigint NOT NULL DEFAULT 0, created_at timestamptz NOT NULL,
  CHECK ((position='ALCALDIA' AND municipality_code IS NOT NULL) OR (position='PRESIDENCIA' AND municipality_code IS NULL)));
CREATE UNIQUE INDEX uq_cand_person  ON candidacies.candidacy (election_id, candidate_cui) WHERE status <> 'RECHAZADO';
CREATE UNIQUE INDEX uq_cand_pres    ON candidacies.candidacy (election_id, party_id) WHERE position='PRESIDENCIA' AND status <> 'RECHAZADO';
CREATE UNIQUE INDEX uq_cand_alc     ON candidacies.candidacy (election_id, party_id, municipality_code) WHERE position='ALCALDIA' AND status <> 'RECHAZADO';
CREATE TABLE candidacies.candidacy_review (... igual que party_review ...);
-- Papeleta congelada al programar
CREATE TABLE candidacies.ballot_entry (
  election_id uuid NOT NULL, candidacy_id uuid NOT NULL,
  position varchar(10) NOT NULL, municipality_code varchar(6),
  PRIMARY KEY (election_id, candidacy_id));
```

## registration
```sql
CREATE TABLE registration.voter_registration (
  id uuid PRIMARY KEY, election_id uuid NOT NULL, citizen_cui varchar(13) NOT NULL,
  table_id uuid NOT NULL, center_id uuid NOT NULL,
  department_code varchar(4) NOT NULL, municipality_code varchar(6) NOT NULL,
  enabled_at_registration boolean NOT NULL, registered_at timestamptz NOT NULL,
  UNIQUE (election_id, citizen_cui));
```

## voting  (privacidad: ¡sin ninguna columna que enlace participación y papeleta!)
```sql
CREATE TABLE voting.participation (
  election_id uuid NOT NULL, citizen_cui varchar(13) NOT NULL, table_id uuid NOT NULL,
  voted_on date NOT NULL,                 -- granularidad gruesa a propósito (ver 10)
  PRIMARY KEY (election_id, citizen_cui));           -- única por elección y ciudadano
CREATE TABLE voting.ballot (
  id uuid PRIMARY KEY,                     -- UUID aleatorio v4 (nunca secuencial)
  election_id uuid NOT NULL, municipality_code varchar(6) NOT NULL);
  -- sin created_at, sin table_id, sin cui
CREATE TABLE voting.selection (
  ballot_id uuid NOT NULL REFERENCES voting.ballot(id), position varchar(10) NOT NULL,
  candidacy_id uuid,                       -- null = voto en blanco
  blank boolean NOT NULL DEFAULT false,
  PRIMARY KEY (ballot_id, position),       -- una por cargo
  CHECK ((blank AND candidacy_id IS NULL) OR (NOT blank AND candidacy_id IS NOT NULL)));
```

## results
```sql
CREATE TABLE results.election_result (
  election_id uuid PRIMARY KEY, publication_status varchar(12) NOT NULL
    CHECK (publication_status IN ('SIN_PUBLICAR','PRELIMINAR','DEFINITIVO')),
  tallied_at timestamptz NOT NULL, preliminary_published_at timestamptz, final_published_at timestamptz);
CREATE TABLE results.result_line (
  id uuid PRIMARY KEY, election_id uuid NOT NULL REFERENCES results.election_result(election_id),
  position varchar(10) NOT NULL, scope varchar(12) NOT NULL CHECK (scope IN ('NACIONAL','DEPARTAMENTAL','MUNICIPAL')),
  scope_code varchar(6),                    -- null en nacional
  candidacy_id uuid,                        -- null = blancos
  votes int NOT NULL, total_ballots int NOT NULL, percentage numeric(5,2) NOT NULL);
```

## notifications
```sql
CREATE TABLE notifications.notification (
  id uuid PRIMARY KEY, recipient varchar(254) NOT NULL,
  process varchar(30) NOT NULL,            -- PARTIDO | CANDIDATURA | EMPADRONAMIENTO
  process_ref uuid, subject varchar(200) NOT NULL, body text NOT NULL, reason varchar(500),
  status varchar(10) NOT NULL CHECK (status IN ('PENDIENTE','ENVIADA','FALLIDA')),
  attempts int NOT NULL DEFAULT 0, error varchar(500),
  created_at timestamptz NOT NULL, sent_at timestamptz);
```

## files
```sql
CREATE TABLE files.stored_file (
  id uuid PRIMARY KEY, bucket varchar(60) NOT NULL, object_key varchar(250) NOT NULL,
  original_name varchar(200) NOT NULL, content_type varchar(60) NOT NULL, size_bytes bigint NOT NULL,
  visibility varchar(8) NOT NULL CHECK (visibility IN ('PUBLIC','PRIVATE')),
  owner_ref uuid, uploaded_by varchar(40) NOT NULL, created_at timestamptz NOT NULL,
  UNIQUE (bucket, object_key));
```

> Los DDL anteriores son **punto de partida**: ajustar tipos, nombres y añadir índices según las consultas reales.


---

## Actualización v2 (segmentación para microservicios — ver `08c`)

```sql
-- C-1: ocupación junto al padrón (copia congelada al programar la elección)
CREATE TABLE registration.table_slot (
  table_id uuid PRIMARY KEY, election_id uuid NOT NULL, center_id uuid NOT NULL,
  center_code varchar(20) NOT NULL, table_code varchar(20) NOT NULL,
  department_code varchar(4) NOT NULL, municipality_code varchar(6) NOT NULL,
  capacity int NOT NULL CHECK (capacity > 0), occupied int NOT NULL DEFAULT 0,
  CHECK (occupied >= 0 AND occupied <= capacity));
CREATE INDEX ix_slot_muni ON registration.table_slot (election_id, municipality_code, center_code, table_code);

-- C-2: datos de visualización
ALTER TABLE candidacies.candidacy ADD COLUMN candidate_name varchar(160) NOT NULL;  -- snapshot RENAP al registrar
-- candidacies.ballot_entry agrega: candidate_name, party_name, party_acronym, photo_file_id (NOT NULL)

-- C-3: resultados autosuficientes
ALTER TABLE results.result_line ADD COLUMN candidate_label varchar(160), ADD COLUMN party_label varchar(110);
CREATE UNIQUE INDEX uq_result_line ON results.result_line
  (election_id, position, scope, COALESCE(scope_code,''), COALESCE(candidacy_id,'00000000-0000-0000-0000-000000000000'));

-- C-6: ajustes de integridad
ALTER TABLE identity.account ADD CONSTRAINT ck_citizen_cui CHECK (role <> 'CITIZEN' OR cui IS NOT NULL);
CREATE INDEX ix_ballot_scope ON voting.ballot (election_id, municipality_code);
CREATE INDEX ix_selection_cand ON voting.selection (candidacy_id);
ALTER TABLE files.stored_file ADD COLUMN kind varchar(10) NOT NULL CHECK (kind IN ('LOGO','PHOTO','PARTY_DOC','LEGAL_DOC'));

-- C-5 (opcional): outbox por módulo emisor
CREATE TABLE parties.outbox_event (id uuid PRIMARY KEY, event_type varchar(60) NOT NULL,
  payload jsonb NOT NULL, occurred_at timestamptz NOT NULL, published_at timestamptz);
```
> En el repositorio estos cambios van **dentro** de las migraciones `V1` de cada módulo (no como `ALTER`), porque aún no hay datos en producción.
