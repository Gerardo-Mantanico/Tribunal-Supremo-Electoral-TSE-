# 08c · Segmentación de la base de datos para evolucionar a microservicios

**Meta:** hoy un monolito modular; mañana, servicios independientes. El criterio de diseño es:

> **Extraer uno de los cuatro módulos debe ser mover sus esquemas internos y su código, no rediseñar el modelo.**

El monolito tiene cuatro módulos de negocio: `gestion` (elecciones, centros, partidos y candidaturas), `electorado` (identidad, RENAP y padrón), `voting` y `results`. Los esquemas `identity`, `renap`, etc. son particiones internas de persistencia, no módulos adicionales. `files` y `notifications` son soporte técnico en `platform`. Este documento fija reglas de segmentación y una posible ruta futura; hoy sigue siendo un solo despliegue y una sola instancia de PostgreSQL.

---

## 1. Reglas de segmentación (verificables)

| # | Regla | Cómo se verifica |
|---|---|---|
| R1 | **Propiedad de datos por uno de los cuatro módulos**; los esquemas por capacidad son namespaces internos | Entidades con `@Table(schema = "<capacidad>")`; cada módulo de negocio accede a todos sus esquemas internos, pero no a datos de otro módulo |
| R2 | **Cero llaves foráneas entre esquemas** | Prueba de integración sobre `pg_constraint` (sección 7) |
| R3 | **Cero joins, vistas o triggers entre esquemas** | Prueba sobre `information_schema.views` y revisión de consultas nativas |
| R4 | Las referencias que cruzan un límite de módulo son **ids opacos o códigos de negocio estables** (`election_id`, `municipality_code`, `cui`), nunca entidades enlazadas | ArchUnit: ninguna entidad JPA referencia clases de otro módulo |
| R5 | **Ids generados en la aplicación** (UUID), sin secuencias compartidas | Revisión de migraciones |
| R6 | Lo que un módulo necesita de otro **y debe seguir disponible aunque el otro caiga** se guarda como **snapshot propio** | Sección 3 |
| R7 | Migraciones Flyway por esquema interno/capacidad, agrupadas bajo uno de los cuatro módulos | Sección 6 |
| R8 | Operaciones que mutan datos de **dos módulos** se tratan como **costuras** documentadas (sección 3), no como transacciones "normales" | Tabla de costuras |
| R9 | Los eventos entre módulos son **contratos con datos primitivos** (sin entidades ni selecciones de voto) | Revisión de `api/events` |
| R10 | Reglas que cruzan módulos se validan en la **aplicación**; la BD no puede ayudar, y eso se compensa con pruebas | `12-estrategia-de-pruebas.md` |

---

## 2. Qué ya está bien segmentado

- Propiedad por los cuatro módulos y sin FK entre esquemas (R1, R2).
- UUID generados en la aplicación (R5).
- `registration` ya guarda un **snapshot** de municipio, departamento y habilitación (R6).
- Participación y papeleta viven **en el mismo esquema** (`voting`): su transacción es local y seguirá siéndolo cuando `voting` sea un servicio.
- Notificaciones por **eventos post-commit**: ya es asíncrono, así que casi no cambia.
- Archivos: solo ids y metadatos; el binario ya está fuera.
- Los códigos de departamento y municipio son **claves de negocio estables** del catálogo RENAP, no ids internos.

---

## 3. Auditoría: costuras (puntos de acoplamiento)

Una **costura** es un lugar donde hoy dos módulos cooperan dentro de una transacción o una llamada en proceso, y que en microservicios se convertiría en red. La columna final dice qué hacer **ahora**.

Los nombres listados en la tabla identifican capacidades internas. Las
interacciones entre `elections`, `venues`, `parties` y `candidacies` ocurren
dentro de `gestion`; solo las llamadas entre `gestion`, `electorado`, `voting`
y `results` cruzan una API pública de módulo.

| # | Operación | Módulos / capacidades | Hoy (monolito) | Mañana (servicios) | Riesgo | Acción ahora |
|---|---|---|---|---|---|---|
| S1 | **Empadronar (UC-21)**: ocupar cupo + registrar padrón | `electorado.registration`; snapshot recibido de `gestion` | `UPDATE` en `registration.table_slot` + `INSERT` en `registration.voter_registration`, **una transacción local** | La asignación sigue local al servicio `electorado`; el snapshot se intercambia al programar | Medio: disponibilidad del snapshot al programar | **Cambio C-1**: mantener la ocupación en `registration` |
| S2 | **Programar (UC-06)**: congelar papeleta y estructura | `elections` + `candidacies` + `venues` + `registration` | Todo en la misma transacción | Orquestación asíncrona; cada módulo congela lo suyo | Medio | Eventos idempotentes + C-1 (el cupo se inicializa al programar) |
| S3 | **Cerrar y escrutar (UC-08)** | `elections` + `results` + `voting` | `ElectionClosed` dentro de la transacción | Cierre y escrutinio con consistencia eventual | Medio | Listener idempotente; `results` consulta **agregados** a `voting`, no filas |
| S4 | **Publicar definitivos (UC-10)**: resultados `DEFINITIVO` + elección `PUBLICADA` | `results` + `elections` | Misma transacción | Saga de dos pasos | Medio | Documentar el orden: primero `results`, luego `elections`; reintentable |
| S5 | **Votar (UC-24)**: lee elección, padrón y papeleta | `voting` + `elections` + `registration` + `candidacies` | Llamadas en proceso a `core.moduleapi` | Llamadas HTTP o réplicas locales | Medio | Los datos de padrón y papeleta están **congelados** tras PROGRAMADA: se pueden cachear sin riesgo. Solo el estado ABIERTA/hora de cierre debe consultarse fresco |
| S6 | **Revisar (UC-18)** y notificar | `parties`/`candidacies` + `identity` + `notifications` | Evento post-commit; el correo del representante se consulta a `identity` | Evento + consulta de correo | Bajo | El evento ya debe **llevar el correo** del destinatario (R9) |
| S7 | **Resultados y PDF** muestran nombres de candidatos y partidos | `results` + `candidacies` + `parties` | `results` consulta a otros módulos al renderizar | Dependencia en lectura en cada consulta pública | **Medio-alto** | **Cambios C-2 y C-3**: snapshot de etiquetas |
| S8 | **Papeleta del votante** muestra nombre, partido y foto | `voting` + `candidacies` | Consulta en vivo | Igual que S7 | Medio | **Cambio C-2**: `ballot_entry` con datos de visualización |
| S9 | **Registrar candidatura / partido** + archivos | `candidacies`/`parties` + `files` | Subida y metadatos | Llamada a servicio de archivos | Bajo | Ya compensa con borrado si falla la BD |
| S10 | **Participación pública** por ámbito | `results` + `registration` + `voting` + `renap` | `results` combina conteos | Tres llamadas agregadas | Bajo | Las APIs de `registration` y `voting` devuelven **conteos agregados**, nunca filas |
| S11 | **Validar municipio, centro y candidatura** (alcaldía) | `candidacies` + `venues`, `venues` + `candidacies` | Consulta cruzada | Consulta entre servicios | Bajo | Se hace en tiempo de configuración, no en el camino caliente |

**Conclusión de la auditoría:** los riesgos de diseño originales eran **S1**
(ocupación separada del padrón) y **S7/S8** (datos de visualización leídos en
vivo). C-1 deja ocupación y padrón en el mismo esquema; C-2/C-3 hacen
autosuficientes la papeleta congelada y los resultados. Las costuras restantes
entre módulos de negocio se concentran en programación, cierre/publicación,
voto y consultas agregadas (S2–S5 y S10).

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
- La copia se crea al programar la elección (S2): el adaptador de `gestion` implementa el puerto de snapshot definido por `electorado`; `registration` guarda la copia en su esquema.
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

Para el día que los eventos crucen red. **No es obligatoria para entregar** (P2); si se hace, una por módulo emisor, nunca compartida. Sus filas pueden persistirse en un esquema interno de ese módulo; no crean un módulo nuevo.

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

| Esquema interno | Módulo dueño | Tablas | Referencias lógicas que guarda | Servicio futuro sugerido |
|---|---|---|---|---|
| `identity` | `electorado` | `account` | — | `electorado` |
| `renap` | `electorado` | `department`, `municipality` (+ `citizen_cache` opcional) | — | `electorado` |
| `elections` | `gestion` | `election` | — | `gestion` |
| `venues` | `gestion` | `center`, `voting_table` | `election_id`, códigos de depto/municipio | `gestion` |
| `parties` | `gestion` | `party`, `party_review` (+ outbox) | `election_id`, `representative_cui`, `*_file_id` | `gestion` |
| `candidacies` | `gestion` | `candidacy`, `candidacy_review`, `ballot_entry` (+ outbox) | `election_id`, `party_id`, `candidate_cui`, `*_file_id`, código de municipio | `gestion` |
| `registration` | `electorado` | `voter_registration`, `table_slot` (+ outbox) | `election_id`, `citizen_cui`, `table_id`, `center_id`, códigos territoriales | `electorado` |
| `voting` | `voting` | `participation`, `ballot`, `selection` | `election_id`, `citizen_cui`, `table_id`, `candidacy_id`, código de municipio | `voting` (aislado por privacidad y por carga) |
| `results` | `results` | `election_result`, `result_line` | `election_id`, `candidacy_id`, códigos territoriales | `results` |
| `notifications` | `platform` | `notification` | `process_ref` | Adaptador técnico |
| `files` | `platform` | `stored_file` | `owner_ref` | Adaptador técnico |

Una futura extracción debe empezar por uno de los cuatro módulos completos,
incluyendo sus capacidades internas y esquemas; no por cada esquema como si
fuera un módulo actual.

---

## 6. Migraciones por esquema interno (Flyway)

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
    <esquema>/      V1000__demo_data.sql            -- solo con el perfil `demo`
```

- La configuración Flyway puede tener una instancia por esquema interno: `locations = classpath:db/migration/<esquema>`, `schemas = <esquema>`, `table = flyway_history_<esquema>`, `createSchemas = true`. Esto es organización de migraciones, no crea módulos Java.
- Como no hay FK entre esquemas, el orden de migración se controla en el arranque cuando sí existen dependencias de datos semilla. Al extraer un módulo, se llevan juntas todas sus carpetas de migración y su historial.
- Los datos demo se agrupan bajo el módulo propietario y se aplican al esquema interno correspondiente; los ids compartidos deben ser fijos y documentados.
- Una configuración central puede recorrer el mapa `módulo → esquemas` y ejecutar las migraciones.

---

## 7. Cómo hacer cumplir la segmentación desde hoy

| Control | Qué detecta | Cuándo |
|---|---|---|
| Prueba de integración sobre `pg_constraint`: ninguna FK con `conrelid` y `confrelid` en esquemas distintos | R2 | Cada `verify` (Testcontainers) |
| Prueba sobre `information_schema.views` y `pg_trigger`: cero objetos que referencien dos esquemas | R3 | Cada `verify` |
| ArchUnit: entidades JPA asociadas a un solo módulo dueño; sin asociaciones JPA entre módulos | R1, R4 | Cada build |
| ArchUnit: dependencias entre los cuatro módulos solo por API pública | Modularidad | Cada build |
| Revisión/regex en consultas nativas: el SQL solo accede a esquemas propiedad del módulo | R1, R3 | Cada build |
| *(Opcional, si sobra tiempo)* roles PostgreSQL para los cuatro módulos con permisos sobre todos sus esquemas | R1 a nivel de BD | Perfil de pruebas |

**Sobre varios `DataSource` (uno por módulo):** no se recomienda ahora. Un solo `DataSource` preserva las transacciones locales del monolito. Las pruebas de arriba dan el 90 % del valor sin introducir límites de infraestructura prematuros.

---

## 8. Ruta de extracción

| Nivel | Estado | Qué se hace |
|---|---|---|
| **0 (entrega)** | Una instancia, cuatro módulos, esquemas internos por capacidad y una aplicación | Todo lo de este documento |
| **1** | Mismo clúster, **una base de datos por módulo extraído** | Copiar todos los esquemas internos propiedad del módulo y cambiar la URL del servicio |
| **2** | **Instancia o clúster por servicio** | Replicación lógica o migración; el esquema se va con el servicio |
| **3** | Tecnología distinta cuando convenga (p. ej. `results` en solo-lectura o `notifications` en cola) | Solo si hay motivo |

**Receta para extraer uno de los cuatro módulos `X`:**
1. Confirmar que pasan las pruebas de segmentación (sección 7).
2. Convertir su `core.moduleapi` Java en un contrato HTTP/gRPC (OpenAPI), manteniendo los mismos DTOs.
3. Sustituir las llamadas en proceso por clientes HTTP detrás del **mismo puerto** (los adapters ya existen por la Clean Architecture).
4. Mover todas las carpetas `db/migration/<esquema>` y los datos `db/demo`
   propiedad de `X` al repositorio nuevo; migrar sus esquemas.
5. Cambiar los eventos en proceso por mensajería (usar la *outbox* de C-5) y añadir una tabla `processed_event` en los consumidores para idempotencia.
6. Reemplazar cada costura (S1…S11) por su patrón de la tabla de la sección 3.

**Orden recomendado para probar extracción de módulos** (de menor a mayor
acoplamiento): `results` → `voting` → `electorado` → `gestion`. `platform` puede
externalizar sus adaptadores técnicos por separado, sin convertirlos en módulos
de negocio.

---

## 9. Qué NO conviene hacer ahora (quedan 5 días)

| Tentación | Por qué esperar |
|---|---|
| Un `DataSource` y `EntityManagerFactory` por módulo | Rompe transacciones multi-módulo y suma mucha configuración |
| Kafka/RabbitMQ y mensajería real | Los eventos de Spring en proceso bastan; la *outbox* es opcional |
| Replicar datos entre esquemas con triggers o vistas | Viola R3 |
| Un servicio de "catálogos compartidos" | Los catálogos RENAP ya viven en `renap`; el resto se guarda como snapshot |
| Separar físicamente la BD de `voting` | Útil después; hoy basta con su esquema aislado |

**Qué sí hacer ahora (costo bajo, valor alto):** C-1, C-2, C-3 (cambios de tablas), Flyway por esquema interno agrupado bajo los cuatro módulos (sección 6) y las pruebas de la sección 7. Todo lo demás queda documentado como ruta.

---

## 10. Impacto en otros documentos

| Documento | Ajuste |
|---|---|
| `08-modelo-de-datos.md` | Actualizado con C-1, C-2, C-3, C-5 y C-6 (ver sección "Actualización v2" al final) |
| `08b-justificacion-de-tablas.md` | Aviso al inicio con las tablas afectadas |
| `06-modulos-y-limites.md` | Los cuatro módulos y la inversión de puertos entre `electorado.registration` y `gestion.venues` |
| `07b-mapa-slices-vsa-clean.md` | Mapa de slices por capacidad interna, agrupados en cuatro módulos |
| `13-plan-de-implementacion.md` | C-1 se implementa en `electorado.registration`; su snapshot se obtiene desde `gestion` mediante el puerto definido por `electorado` |
