# 08c · Segmentación de la base de datos para evolucionar a microservicios

**Meta:** hoy un monolito modular; mañana, servicios independientes. El criterio de diseño es:

> **Extraer un módulo debe ser mover su esquema y su código, no rediseñar el modelo.**

Este documento (1) fija las reglas de segmentación, (2) audita el modelo de `08` buscando acoplamientos, (3) propone los cambios que valen la pena **ahora** y (4) deja la ruta para separar después. Sigue siendo un solo despliegue y una sola instancia de PostgreSQL; el enunciado lo exige así.

---

## 1. Reglas de segmentación (verificables)

| # | Regla | Cómo se verifica |
|---|---|---|
| R1 | **Un esquema por módulo**; solo el módulo dueño lee o escribe sus tablas | Entidades con `@Table(schema = "<modulo>")` y consultas nativas solo sobre su esquema (ArchUnit + prueba de texto sobre SQL) |
| R2 | **Cero llaves foráneas entre esquemas** | Prueba de integración sobre `pg_constraint` (sección 7) |
| R3 | **Cero joins, vistas o triggers entre esquemas** | Prueba sobre `information_schema.views` y revisión de consultas nativas |
| R4 | Las referencias a otro módulo son **ids opacos o códigos de negocio estables** (`election_id`, `municipality_code`, `cui`), nunca entidades enlazadas (`@ManyToOne` entre módulos prohibido) | ArchUnit: ninguna entidad JPA referencia clases de otro módulo |
| R5 | **Ids generados en la aplicación** (UUID), sin secuencias compartidas | Revisión de migraciones |
| R6 | Lo que un módulo necesita de otro **y debe seguir disponible aunque el otro caiga** se guarda como **snapshot propio** | Sección 3 |
| R7 | **Migraciones Flyway por módulo**, con tabla de historial propia | Sección 6 |
| R8 | Operaciones que mutan datos de **dos módulos** se tratan como **costuras** documentadas (sección 3), no como transacciones "normales" | Tabla de costuras |
| R9 | Los eventos entre módulos son **contratos con datos primitivos** (sin entidades ni selecciones de voto) | Revisión de `api/events` |
| R10 | Reglas que cruzan módulos se validan en la **aplicación**; la BD no puede ayudar, y eso se compensa con pruebas | `12-estrategia-de-pruebas.md` |

---

## 2. Qué ya está bien segmentado

- Esquema por módulo y sin FK entre esquemas (R1, R2).
- UUID generados en la aplicación (R5).
- `registration` ya guarda un **snapshot** de municipio, departamento y habilitación (R6).
- Participación y papeleta viven **en el mismo esquema** (`voting`): su transacción es local y seguirá siéndolo cuando `voting` sea un servicio.
- Notificaciones por **eventos post-commit**: ya es asíncrono, así que casi no cambia.
- Archivos: solo ids y metadatos; el binario ya está fuera.
- Los códigos de departamento y municipio son **claves de negocio estables** del catálogo RENAP, no ids internos.

---

## 3. Auditoría: costuras (puntos de acoplamiento)

Una **costura** es un lugar donde hoy dos módulos cooperan dentro de una transacción o una llamada en proceso, y que en microservicios se convertiría en red. La columna final dice qué hacer **ahora**.

| # | Operación | Módulos | Hoy (monolito) | Mañana (servicios) | Riesgo | Acción ahora |
|---|---|---|---|---|---|---|
| S1 | **Empadronar (UC-21)**: ocupar cupo + registrar padrón | `registration` + `venues` | Un `UPDATE` en `venues.voting_table` y un `INSERT` en `registration`, **una transacción** | Transacción distribuida (saga con compensación) | **Alto**: es el requisito de concurrencia | **Cambio C-1**: mover la ocupación a `registration` |
| S2 | **Programar (UC-06)**: congelar papeleta y estructura | `elections` + `candidacies` + `venues` + `registration` | Todo en la misma transacción | Orquestación asíncrona; cada módulo congela lo suyo | Medio | Eventos idempotentes + C-1 (el cupo se inicializa al programar) |
| S3 | **Cerrar y escrutar (UC-08)** | `elections` + `results` + `voting` | `ElectionClosed` dentro de la transacción | Cierre y escrutinio con consistencia eventual | Medio | Listener idempotente; `results` consulta **agregados** a `voting`, no filas |
| S4 | **Publicar definitivos (UC-10)**: resultados `DEFINITIVO` + elección `PUBLICADA` | `results` + `elections` | Misma transacción | Saga de dos pasos | Medio | Documentar el orden: primero `results`, luego `elections`; reintentable |
| S5 | **Votar (UC-24)**: lee elección, padrón y papeleta | `voting` + `elections` + `registration` + `candidacies` | Llamadas a `api` en proceso | Llamadas HTTP o réplicas locales | Medio | Los datos de padrón y papeleta están **congelados** tras PROGRAMADA: se pueden cachear sin riesgo. Solo el estado ABIERTA/hora de cierre debe consultarse fresco |
| S6 | **Revisar (UC-18)** y notificar | `parties`/`candidacies` + `identity` + `notifications` | Evento post-commit; el correo del representante se consulta a `identity` | Evento + consulta de correo | Bajo | El evento ya debe **llevar el correo** del destinatario (R9) |
| S7 | **Resultados y PDF** muestran nombres de candidatos y partidos | `results` + `candidacies` + `parties` | `results` consulta a otros módulos al renderizar | Dependencia en lectura en cada consulta pública | **Medio-alto** | **Cambios C-2 y C-3**: snapshot de etiquetas |
| S8 | **Papeleta del votante** muestra nombre, partido y foto | `voting` + `candidacies` | Consulta en vivo | Igual que S7 | Medio | **Cambio C-2**: `ballot_entry` con datos de visualización |
| S9 | **Registrar candidatura / partido** + archivos | `candidacies`/`parties` + `files` | Subida y metadatos | Llamada a servicio de archivos | Bajo | Ya compensa con borrado si falla la BD |
| S10 | **Participación pública** por ámbito | `results` + `registration` + `voting` + `renap` | `results` combina conteos | Tres llamadas agregadas | Bajo | Las APIs de `registration` y `voting` devuelven **conteos agregados**, nunca filas |
| S11 | **Validar municipio, centro y candidatura** (alcaldía) | `candidacies` + `venues`, `venues` + `candidacies` | Consulta cruzada | Consulta entre servicios | Bajo | Se hace en tiempo de configuración, no en el camino caliente |

**Conclusión de la auditoría:** el modelo estaba casi listo. Los acoplamientos de verdad dañinos eran **S1** (ocupación de mesa en otro esquema que el padrón) y **S7/S8** (datos de visualización leídos en vivo de otros módulos). Se corrigen con tres cambios pequeños.

---

## 4. Cambios al modelo (aplicados en `08`)

### C-1 · La ocupación de mesas pasa a `registration`

**Problema:** en el diseño anterior `venues.voting_table.occupied` se incrementaba desde `registration`. Funcionaba en un monolito (misma transacción), pero al separar servicios habría una transacción entre dos bases de datos justo en la operación más crítica.

**Idea clave:** la estructura de centros y mesas **se congela al programar** la elección (§2 del enunciado). Desde ese momento `venues` no cambia nada, así que `registration` puede tener **su propia copia** de las mesas, y la ocupación y el padrón quedan en el **mismo esquema**.

```sql
-- venues: SOLO configuración (sin ocupación)
CREATE TABLE venues.voting_table (
  id uuid PRIMARY KEY, center_id uuid NOT NULL REFERENCES venues.center(id) ON DELETE CASCADE,
  code varchar(20) NOT NULL, capacity int NOT NULL CHECK (capacity > 0),
  UNIQUE (center_id, code));

-- registration: copia congelada al programar + contador de ocupación
CREATE TABLE registration.table_slot (
  table_id uuid PRIMARY KEY,                -- id de venues.voting_table (referencia lógica)
  election_id uuid NOT NULL,
  center_id uuid NOT NULL,
  center_code varchar(20) NOT NULL, table_code varchar(20) NOT NULL,
  department_code varchar(4) NOT NULL, municipality_code varchar(6) NOT NULL,
  capacity int NOT NULL CHECK (capacity > 0),
  occupied int NOT NULL DEFAULT 0,
  CHECK (occupied >= 0 AND occupied <= capacity));
CREATE INDEX ix_slot_muni ON registration.table_slot (election_id, municipality_code, center_code, table_code);
```

- `UPDATE registration.table_slot SET occupied = occupied + 1 WHERE ... AND occupied < capacity` y `INSERT INTO registration.voter_registration` ocurren en **un mismo esquema** → ACID local, hoy y después.
- La copia se crea al programar la elección (S2): `registration` recibe la estructura desde `venues` (API `VenueSnapshotApi`) y la inserta en la misma transacción de "programar".
- **Reportes de ocupación** (§11 del enunciado, solo admin) salen **completos de `registration`**: el snapshot ya trae departamento, municipio, centro y mesa.
- RF-22/23 y las pruebas de integración #1 no cambian: el `UPDATE` condicional y el `CHECK` siguen siendo el mecanismo.

**Costo:** una copia de unas pocas filas (6 centros / 12 mesas en la demo). A cambio, la operación más crítica queda dentro de un solo esquema.

### C-2 · Datos de visualización en la candidatura y en la papeleta congelada

**Problema:** el modelo guardaba solo `candidate_cui` y no se guardan nombres (minimización). Pero la papeleta, la consulta pública de candidaturas y los resultados **tienen que mostrar nombres**. Hasta ahora implicaba consultar RENAP o `candidacies` en cada lectura.

```sql
ALTER TABLE candidacies.candidacy ADD COLUMN candidate_name varchar(160) NOT NULL; -- snapshot de RENAP al registrar

-- papeleta congelada: ya trae todo lo que se muestra
CREATE TABLE candidacies.ballot_entry (
  election_id uuid NOT NULL, candidacy_id uuid NOT NULL,
  position varchar(10) NOT NULL, municipality_code varchar(6),
  candidate_name varchar(160) NOT NULL,
  party_name varchar(100) NOT NULL, party_acronym varchar(10) NOT NULL,
  photo_file_id uuid NOT NULL,
  PRIMARY KEY (election_id, candidacy_id));
```

- Justificación de privacidad: el nombre de un candidato **aprobado** es información pública del proceso; se guarda solo ese dato (no apellidos separados, ni fecha de nacimiento, ni residencia).
- Con esto, `voting` y la consulta de papeleta dependen de **una sola tabla de un solo módulo** (`ballot_entry`), no de `candidacies` + `parties` + `files` + `renap`.

### C-3 · Resultados autosuficientes

```sql
ALTER TABLE results.result_line
  ADD COLUMN candidate_label varchar(160),   -- null en voto en blanco
  ADD COLUMN party_label varchar(110);
CREATE UNIQUE INDEX uq_result_line ON results.result_line
  (election_id, position, scope, COALESCE(scope_code,''), COALESCE(candidacy_id, '00000000-0000-0000-0000-000000000000'));
```

- Al escrutar se copian las etiquetas desde `candidacies.BallotApi`. El PDF y el JSON salen **solo de `results`**; los resultados publicados no cambian aunque otro módulo cambie o no esté disponible.
- El índice único corrige también el hallazgo H1 de `08b`.

### C-4 · Contratos de eventos con datos suficientes (no cambia tablas)

| Evento | Productor | Payload mínimo |
|---|---|---|
| `ReviewCompleted` | `parties`, `candidacies` | `process` (PARTIDO/CANDIDATURA), `requestId`, `status`, `reason`, **`recipientEmail`**, `electionCode` |
| `VoterRegistered` | `registration` | `electionCode`, **`recipientEmail`**, `centerName`, `tableCode` |
| `ElectionScheduled` / `Opened` / `Closed` / `Published` | `elections` | `electionId`, `electionCode`, `occurredAt` |
| `VoteCast` (opcional) | `voting` | `electionId`, `municipalityCode`. **Nunca** selecciones, id de papeleta ni CUI |

`recipientEmail` se resuelve en el productor llamando a `identity` **al publicar**, de modo que `notifications` no necesita consultar a nadie.

### C-5 · Tabla de eventos de salida (*outbox*), opcional y por módulo

Para el día que los eventos crucen red. **No es obligatoria para entregar** (P2); si se hace, una por módulo emisor, nunca compartida.

```sql
CREATE TABLE parties.outbox_event (       -- idéntica en candidacies, registration, elections
  id uuid PRIMARY KEY, event_type varchar(60) NOT NULL, payload jsonb NOT NULL,
  occurred_at timestamptz NOT NULL, published_at timestamptz);
CREATE INDEX ix_outbox_pending ON parties.outbox_event (occurred_at) WHERE published_at IS NULL;
```

Se escribe en la **misma transacción** del trámite. Esto resuelve la duda de "qué pasa si la aplicación muere entre el commit y el envío del correo".

### C-6 · Pequeños ajustes de integridad local (de `08b`)

- `identity.account`: `CHECK (role <> 'CITIZEN' OR cui IS NOT NULL)` (H9).
- Índices `voting.ballot (election_id, municipality_code)` y `voting.selection (candidacy_id)` (H3).
- `files.stored_file`: columna `kind` (`LOGO`, `PHOTO`, `PARTY_DOC`, `LEGAL_DOC`) (H2).

---

## 5. Mapa de propiedad de datos

| Esquema | Dueño | Tablas | Referencias lógicas que guarda | Servicio futuro sugerido |
|---|---|---|---|---|
| `identity` | identity | `account` | — | **Identidad** |
| `renap` | renap | `department`, `municipality` (+ `citizen_cache` opcional) | — | **Adaptador RENAP** (capa anticorrupción) |
| `elections` | elections | `election` | — | **Configuración electoral** (con `venues`) |
| `venues` | venues | `center`, `voting_table` | `election_id`, códigos de depto/municipio | **Configuración electoral** |
| `parties` | parties | `party`, `party_review` (+ outbox) | `election_id`, `representative_cui`, `*_file_id` | **Organizaciones políticas** (con `candidacies`) |
| `candidacies` | candidacies | `candidacy`, `candidacy_review`, `ballot_entry` (+ outbox) | `election_id`, `party_id`, `candidate_cui`, `*_file_id`, código de municipio | **Organizaciones políticas** |
| `registration` | registration | `voter_registration`, `table_slot` (+ outbox) | `election_id`, `citizen_cui`, `table_id`, `center_id`, códigos territoriales | **Padrón** |
| `voting` | voting | `participation`, `ballot`, `selection` | `election_id`, `citizen_cui`, `table_id`, `candidacy_id`, código de municipio | **Votación** (aislado por privacidad y por carga) |
| `results` | results | `election_result`, `result_line` | `election_id`, `candidacy_id`, códigos territoriales | **Resultados** |
| `notifications` | notifications | `notification` | `process_ref` | **Notificaciones** |
| `files` | files | `stored_file` | `owner_ref` | **Archivos** |

Agruparlos así evita el exceso de servicios: 11 módulos pueden terminar como 7-8 servicios. La agrupación no es obligatoria; el esquema por módulo permite cualquier combinación.

---

## 6. Migraciones por módulo (Flyway)

```
src/main/resources/db/
  migration/
    identity/       V1__create_account.sql
    renap/          V1__create_catalogs.sql
    elections/      V1__create_election.sql
    venues/         V1__create_center_table.sql
    parties/        V1__create_party.sql
    candidacies/    V1__create_candidacy.sql
    registration/   V1__create_registration_and_slots.sql
    voting/         V1__create_participation_ballot_selection.sql
    results/        V1__create_results.sql
    notifications/  V1__create_notification.sql
    files/          V1__create_stored_file.sql
  demo/
    <modulo>/       V1000__demo_data.sql            -- solo con el perfil `demo`
```

- **Un bean de Flyway por módulo**: `locations = classpath:db/migration/<modulo>`, `schemas = <modulo>`, `table = flyway_history_<modulo>` (dentro de su propio esquema), `createSchemas = true`.
- Como no hay FK entre esquemas, **el orden entre módulos no importa**; se pueden migrar en cualquier orden y, al extraer un servicio, la carpeta del módulo se lleva consigo su historial.
- Los datos demo siguen la misma regla: cada módulo carga **sus** datos. Los datos que dependen de otros (p. ej. padrón con mesas) usan ids conocidos, fijos y documentados, no joins entre esquemas.
- Implementación: una clase `@Configuration` que recorre la lista de módulos y ejecuta `Flyway.configure()...migrate()` en el arranque (~30 líneas).

---

## 7. Cómo hacer cumplir la segmentación desde hoy

| Control | Qué detecta | Cuándo |
|---|---|---|
| Prueba de integración sobre `pg_constraint`: ninguna FK con `conrelid` y `confrelid` en esquemas distintos | R2 | Cada `verify` (Testcontainers) |
| Prueba sobre `information_schema.views` y `pg_trigger`: cero objetos que referencien dos esquemas | R3 | Cada `verify` |
| ArchUnit: entidades JPA solo con `schema` igual al de su módulo; sin asociaciones entre módulos | R1, R4 | Cada build |
| ArchUnit: ningún módulo importa `infrastructure`, `features` o `domain` de otro | Modularidad | Cada build |
| Revisión/regex en consultas nativas: solo nombres de tablas del propio esquema | R1, R3 | Cada build |
| *(Opcional, si sobra tiempo)* un **rol de PostgreSQL por módulo** con permisos solo sobre su esquema | R1 a nivel de BD | Perfil de pruebas |

**Sobre varios `DataSource` (uno por módulo):** no se recomienda ahora. Rompería las transacciones que hoy cruzan módulos (S2, S3, S4) sin que haya un beneficio inmediato, y consume días que no hay. Las pruebas de arriba dan el 90 % del valor.

---

## 8. Ruta de extracción

| Nivel | Estado | Qué se hace |
|---|---|---|
| **0 (entrega)** | Una instancia, un esquema por módulo, una aplicación | Todo lo de este documento |
| **1** | Mismo clúster, **una base de datos por servicio** | Separar con `pg_dump -n <esquema>`; cambiar la URL del módulo |
| **2** | **Instancia o clúster por servicio** | Replicación lógica o migración; el esquema se va con el servicio |
| **3** | Tecnología distinta cuando convenga (p. ej. `results` en solo-lectura o `notifications` en cola) | Solo si hay motivo |

**Receta para extraer un módulo `X`:**
1. Confirmar que pasan las pruebas de segmentación (sección 7).
2. Convertir su `api` Java en un contrato HTTP/gRPC (OpenAPI), manteniendo los mismos DTOs.
3. Sustituir las llamadas en proceso por clientes HTTP detrás del **mismo puerto** (los adapters ya existen por la Clean Architecture).
4. Mover `db/migration/X` y `db/demo/X` al repositorio nuevo; migrar el esquema.
5. Cambiar los eventos en proceso por mensajería (usar la *outbox* de C-5) y añadir una tabla `processed_event` en los consumidores para idempotencia.
6. Reemplazar cada costura (S1…S11) por su patrón de la tabla de la sección 3.

**Orden recomendado de extracción** (de menos a más riesgoso):
`notifications` → `files` → `renap` → `results` → `voting` → `registration` → `identity` → `parties` + `candidacies` → `elections` + `venues`.

---

## 9. Qué NO conviene hacer ahora (quedan 5 días)

| Tentación | Por qué esperar |
|---|---|
| Un `DataSource` y `EntityManagerFactory` por módulo | Rompe transacciones multi-módulo y suma mucha configuración |
| Kafka/RabbitMQ y mensajería real | Los eventos de Spring en proceso bastan; la *outbox* es opcional |
| Replicar datos entre esquemas con triggers o vistas | Viola R3 |
| Un servicio de "catálogos compartidos" | Los catálogos RENAP ya viven en `renap`; el resto se guarda como snapshot |
| Separar físicamente la BD de `voting` | Útil después; hoy basta con su esquema aislado |

**Qué sí hacer ahora (costo bajo, valor alto):** C-1, C-2, C-3 (cambios de tablas), el Flyway por módulo (sección 6) y las pruebas de la sección 7. Todo lo demás queda documentado como ruta.

---

## 10. Impacto en otros documentos

| Documento | Ajuste |
|---|---|
| `08-modelo-de-datos.md` | Actualizado con C-1, C-2, C-3, C-5 y C-6 (ver sección "Actualización v2" al final) |
| `08b-justificacion-de-tablas.md` | Aviso al inicio con las tablas afectadas |
| `06-modulos-y-limites.md` | `SeatAllocationApi` se mueve de `venues` a `registration` (interno) y `venues` expone `VenueSnapshotApi` |
| `07b-mapa-slices-vsa-clean.md` | Ajustes en los slices de `venues`, `registration` y `scheduleelection` |
| `13-plan-de-implementacion.md` | Sin cambio de fechas: C-1 se implementa dentro de `registration` el día 4 |
