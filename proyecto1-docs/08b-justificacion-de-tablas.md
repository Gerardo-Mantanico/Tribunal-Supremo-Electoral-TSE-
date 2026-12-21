# 08b · Justificación del modelo de tablas y trazabilidad

Este documento responde tres preguntas sobre el modelo físico de `08-modelo-de-datos.md`:

1. **¿Por qué cada tabla está diseñada así?**
2. **¿Cubre todos los RF (`03`), casos de uso (`05`) y secciones del enunciado?**
3. **¿Qué huecos o decisiones discutibles encontré al revisarlo?** (sección 6)

> Los diagramas del chat muestran solo las columnas principales. El DDL completo (con `CHECK`, índices parciales y demás) está en `08`. Cuando haya diferencia, manda `08`.

> **Actualización arquitectónica**: el sistema ahora tiene cuatro módulos de negocio. Los esquemas `identity`, `renap`, `elections`, `venues`, `parties`, `candidacies` y `registration` se conservan como namespaces internos de capacidades y no representan módulos independientes. Tras auditar la segmentación se movió la ocupación de mesas a `registration.table_slot` (C-1) y se agregaron datos de visualización en `candidacy`, `ballot_entry` y `result_line` (C-2, C-3). Donde esta justificación dice que `occupied` está en `venues.voting_table` (secciones 2.6, 2.12 y matrices RF-22, RF-44/45 y UC-21), léase `registration.table_slot`. Los hallazgos H1, H2, H3 y H9 quedan resueltos en `08c`, C-3 y C-6.

---

## 1. Criterios de diseño (valen para todas las tablas)

| # | Criterio | Por qué | Evidencia en el enunciado |
|---|---|---|---|
| C1 | **Propiedad de datos por módulo**, con esquemas internos por capacidad y sin FK entre esquemas | Cada uno de los cuatro módulos posee sus datos; un esquema técnico no se cuenta como módulo | §12 "Una base de datos con propiedad por módulo" |
| C2 | **La base de datos es la última línea de defensa**: `UNIQUE`, `CHECK` e índices parciales, además de las validaciones en código | La concurrencia solo se garantiza de verdad en la BD; las validaciones de aplicación se pueden saltar con dos hilos | §3 "incluso ante solicitudes concurrentes", §8 "aun ante solicitudes simultáneas", §12 pruebas 1-3 |
| C3 | **Máquinas de estado como `varchar` + `CHECK`** (no tablas de catálogo) | Los estados son fijos y pocos; un `CHECK` es más simple y no requiere joins | §2, §4, §10, Figura 4 |
| C4 | **Instantes en `timestamptz`**, zona de negocio America/Guatemala resuelta en la aplicación | Evita errores de zona horaria al comparar plazos | §2 "hora de Guatemala (UTC−6)" |
| C5 | **UUID como clave** (y aleatorio en la papeleta) | No exponer secuencias; en el voto, evitar correlación por orden de inserción | §8 "identificador aleatorio" |
| C6 | **Snapshot en vez de referencia viva** para datos de RENAP | El dato debe conservarse "para toda la elección" aunque RENAP cambie | §6 |
| C7 | **Minimización de datos personales**: no se guardan nombres ni apellidos | Protección de información personal | §7 |
| C8 | **Versión (`version`) en agregados con transiciones** | Bloqueo optimista ante cambios concurrentes de estado | §2 transiciones manuales |

---

## 2. Justificación tabla por tabla

Formato: **Para qué existe · Por qué así · Cumple · Alternativa descartada / costo**.

### 2.1 `identity.account`
- **Para qué:** cuentas de los cuatro perfiles de acceso (admin, revisor, ciudadano; el representante es un rol derivado, no una cuenta distinta).
- **Por qué así:**
  - Una sola tabla con `role` (`ADMIN`, `REVIEWER`, `CITIZEN`) porque no se pide gestión de usuarios; basta distinguir permisos.
  - `login` único sirve para CUI (ciudadano) o usuario (staff).
  - `cui` es `UNIQUE` y nulo para staff → "cada CUI puede tener una sola cuenta".
  - `password_hash` en lugar de contraseña.
  - No existe rol `REPRESENTATIVE`: se deriva de `parties.party.representative_cui`.
- **Cumple:** §1 (perfiles, autorregistro, una cuenta por CUI, representante no manual); §12 (hash). **RF:** 01–07. **UC:** 01, 02, 03.
- **Alternativa descartada:** tabla de roles N:M. Sobra: ningún usuario tiene dos roles de cuenta.
- **Ajuste recomendado:** agregar `CHECK (role <> 'CITIZEN' OR cui IS NOT NULL)` (ver H9).

### 2.2 `renap.department` y `renap.municipality`
- **Para qué:** copia local de los catálogos territoriales.
- **Por qué así:**
  - Los datos son pequeños y casi estáticos.
  - Se necesitan en muchas operaciones: validar que el municipio pertenece al departamento (centros), agrupar resultados presidenciales por departamento, validar el municipio de una alcaldía.
  - `synced_at` permite verificar vigencia.
  - `municipality.department_code` es FK real porque ambas tablas son del mismo esquema.
- **Cumple:** §7 "los códigos... deben corresponder a los catálogos", estrategia documentada (vigencia, duplicados: PK por código y `upsert`); §3 (municipio ∈ departamento); §10 (resultados departamentales). **RF:** 18, 49, 52, 53, 66. **UC:** 11, 26.
- **Alternativa descartada:** consultar RENAP en cada lectura. Haría que resultados y reportes dependieran de un servicio que falla al azar.

### 2.3 `renap.citizen_cache` (opcional)
- **Para qué:** caché corta de ciudadanos.
- **Por qué así:** reduce llamadas repetidas a RENAP (p. ej. validar candidato y luego empadronarlo).
- **Cumple:** §7 (verificar vigencia, manejar errores). **RF:** 52.
- **Costo:** guarda `birth_date` (dato personal). **Recomendación:** no crearla salvo que haga falta; el snapshot de `registration` ya cubre lo exigido. Ver H6.

### 2.4 `elections.election`
- **Para qué:** agregado raíz del calendario y la máquina de estados.
- **Por qué así:**
  - Cinco columnas de fecha y `CHECK` que reproducen el orden de plazos: partidos < candidaturas < empadronamiento ≤ inicio < cierre.
  - `state` con los 5 estados.
  - `code` único.
  - Índice único parcial `((true)) WHERE state <> 'PUBLICADA'` → solo una elección no publicada a la vez, garantizado por la BD.
  - `version` para evitar dos transiciones simultáneas.
  - No hay tabla de cargos: toda elección incluye presidencia y alcaldía, así que es una constante del dominio.
- **Cumple:** §2 completo (campos, reglas de orden, estado automático inicial, una sola activa). **RF:** 08–17. **UC:** 04–10.
- **Alternativa descartada:** tabla `election_position`. Los cargos son fijos por enunciado.

### 2.5 `venues.center`
- **Para qué:** centro electoral perteneciente a una elección.
- **Por qué así:**
  - `UNIQUE (election_id, code)` → "código único dentro de la elección".
  - `department_code` y `municipality_code` son referencias lógicas al catálogo RENAP (otro esquema, sin FK).
  - Índice `(election_id, municipality_code)` para la asignación de mesa y para "municipio con al menos un centro".
  - La capacidad **no** es columna: se calcula como suma de mesas (evita inconsistencia).
- **Cumple:** §3 (campos, reglas), §5 (municipio de alcaldía debe tener centro), §6/§11 (ocupación por centro). **RF:** 18, 20–22, 71. **UC:** 11, 13.

### 2.6 `venues.voting_table`
- **Para qué:** mesa con capacidad y ocupación actual.
- **Por qué así:**
  - `UNIQUE (center_id, code)`.
  - `capacity > 0`.
  - `occupied` está **en la mesa** para poder reservar cupo con un `UPDATE ... WHERE occupied < capacity` atómico.
  - `CHECK (occupied BETWEEN 0 AND capacity)` es el cinturón de seguridad si falla la lógica.
  - FK a `center` con `ON DELETE CASCADE` (mismo esquema).
- **Cumple:** §3 "No debe excederse la capacidad de una mesa, incluso ante solicitudes concurrentes"; §12 prueba de integración #1. **RF:** 19, 22, 23, 45. **UC:** 12, 21.
- **Costo:** `occupied` es un dato derivable del padrón (contar registros por mesa). Se guarda por rendimiento y por atomicidad; el costo es mantenerlo sincronizado, y por eso solo se modifica en la misma transacción que inserta en `voter_registration`.
- **Alternativa descartada:** contar filas del padrón y comparar con la capacidad. No es seguro bajo concurrencia sin bloqueos explícitos.

### 2.7 `parties.party`
- **Para qué:** solicitud/partido inscrito en una elección.
- **Por qué así:**
  - Tres índices únicos **parciales** (`WHERE status <> 'RECHAZADO'`):
    - nombre normalizado `lower(btrim(name))`,
    - siglas normalizadas,
    - representante.
    Con esto la definición de "activo" del enunciado queda en la BD: un rechazado libera nombre, siglas y representante.
  - `phone` con `CHECK` de 8 dígitos.
  - `logo_file_id` y `document_file_id` apuntan por id lógico al módulo `files` (en BD solo referencias).
  - `representative_cui` se fija automáticamente al ciudadano autenticado.
  - Los datos se editan **en sitio** en OBSERVADO; el historial guarda solo cambios de estado.
- **Cumple:** §4 (campos, límites 100/10, unicidad insensible a mayúsculas y espacios, un partido activo por representante, estado inicial PENDIENTE); §12 prueba #3. **RF:** 24–29. **UC:** 14, 15, 20.
- **Alternativa descartada:** versionar los datos del partido. §4 dice que no se exige.

### 2.8 `parties.party_review`
- **Para qué:** historial de revisiones (solo inserciones).
- **Por qué así:** una fila por transición con `from_status`, `to_status`, `reason`, `actor`, `at`; es exactamente el contenido que pide el enunciado ("estado anterior y nuevo, motivo cuando corresponda, fecha y usuario"). `from_status` es nulo en el registro inicial.
- **Cumple:** §4 "se debe conservar el historial... consultable junto con el estado actual". **RF:** 39. **UC:** 18, 19.
- **Por qué dos tablas de historial (partido y candidatura) y no una común:** cada módulo es dueño de su tabla; una tabla compartida rompería el límite C1. La lógica de transición sí es compartida (componente `review`).

### 2.9 `candidacies.candidacy`
- **Para qué:** candidatura a presidencia o alcaldía.
- **Por qué así:**
  - `CHECK` que obliga: ALCALDIA ⇒ `municipality_code` presente; PRESIDENCIA ⇒ nulo (regla "debe omitirse").
  - Tres índices únicos parciales (`status <> 'RECHAZADO'`):
    1. una candidatura activa por persona y elección,
    2. una a presidencia por partido y elección,
    3. una a alcaldía por partido, elección y municipio.
  - `photo_file_id` y `legal_doc_file_id` son referencias a `files`.
  - `party_id` es referencia lógica a `parties` (otro esquema).
- **Cumple:** §5 (campos, cargo/municipio, límites por partido, "no puede tener otra candidatura activa"). **RF:** 30–36. **UC:** 16, 17, 20.
- **Reglas que NO se pueden poner en la BD** (cruzan esquemas) y se validan en el UseCase con tests: candidato ≠ representante del partido; edad ≥ 18; existencia y habilitación en RENAP; municipio con al menos un centro. Ver H11.

### 2.10 `candidacies.candidacy_review`
- Mismo diseño y justificación que `party_review` (RF-39, UC-18/19).

### 2.11 `candidacies.ballot_entry`
- **Para qué:** papeleta congelada (candidaturas aprobadas) al programar la elección.
- **Por qué así:** el enunciado exige que "al programarla se congelan la papeleta y la estructura"; esta tabla materializa ese congelamiento y da una consulta simple y estable ("candidaturas de la papeleta de este municipio"). Se copian `position` y `municipality_code` para no hacer joins con la tabla viva.
- **Cumple:** §2 (congelar papeleta), §5 (solo aprobadas), §8 (papeleta con presidencia y alcaldía del municipio). **RF:** 11, 54, 55. **UC:** 06, 23, 24.
- **Honestidad:** técnicamente es derivable, porque una candidatura APROBADA es final y las revisiones solo ocurren en CONFIGURACION. Se mantiene por claridad y por consultas simples. Es recortable si falta tiempo (ver H5).

### 2.12 `registration.voter_registration`
- **Para qué:** padrón de una elección y mesa asignada (el empadronamiento "no tiene estados").
- **Por qué así:**
  - `UNIQUE (election_id, citizen_cui)` → un solo empadronamiento por elección, aunque lleguen dos solicitudes a la vez.
  - Guarda `department_code`, `municipality_code` y `enabled_at_registration`: el **snapshot** que el enunciado pide conservar "para toda la elección".
  - `table_id` y `center_id` son referencias lógicas a `venues`; `center_id` se copia (desnormalización) para reportes de ocupación por centro sin cruzar esquemas.
  - `registered_at` = "fecha automática".
  - No tiene columna de estado: se registra completo o no se registra.
- **Cumple:** §6 completo; §11 (empadronados y ocupación por depto/municipio/centro/mesa, solo admin); §12 prueba #1. **RF:** 41–48, 71. **UC:** 21, 22, 29.
- **Atomicidad:** la fila se inserta en la misma transacción que `occupied + 1`; si una falla, ambas se revierten.

### 2.13 `voting.participation`
- **Para qué:** registrar **quién** votó.
- **Por qué así:**
  - PK `(election_id, citizen_cui)` es el mecanismo que garantiza "una sola papeleta por ciudadano": el segundo `INSERT` simultáneo viola la PK y se traduce a 409.
  - `table_id` porque el enunciado define la participación como "elección, ciudadano y mesa".
  - `voted_on` es **solo fecha**, no hora: reduce la capacidad de correlacionar con la papeleta.
  - No hay ninguna columna que apunte a la papeleta.
- **Cumple:** §8 (participación única por elección y ciudadano; separada de la papeleta), §9 (conteo de papeletas aceptadas y abstención), §12 prueba #2. **RF:** 57–59, 61. **UC:** 24, 25.

### 2.14 `voting.ballot`
- **Para qué:** registrar **qué** se votó (cabecera).
- **Por qué así:** contiene únicamente `id` (UUID aleatorio), `election_id` y `municipality_code`. No tiene ciudadano, mesa, `created_at` ni secuencia. El municipio es necesario para el escrutinio por municipio y departamento.
- **Cumple:** §8 "Identificador aleatorio, elección, municipio y selecciones... No debe contener referencias al ciudadano ni a la mesa". **RF:** 58–60. **UC:** 24.
- **Inmutabilidad:** sin endpoints de edición; se puede reforzar con un `TRIGGER` que rechace `UPDATE/DELETE`.

### 2.15 `voting.selection`
- **Para qué:** una selección por cargo de cada papeleta.
- **Por qué así:**
  - PK `(ballot_id, position)` → "una por cargo".
  - `blank` + `candidacy_id` con `CHECK` (blanco ⇒ sin candidatura; no blanco ⇒ con candidatura) → el voto en blanco es una opción explícita y **no existe voto nulo**.
  - Una papeleta tiene exactamente dos selecciones (presidencia y alcaldía). Que no falte ninguna se valida en el UseCase antes de insertar.
- **Cumple:** §8 (una opción por cargo, voto en blanco, sin nulo); §10 (votos en blanco en resultados). **RF:** 55, 65. **UC:** 24.

### 2.16 `results.election_result`
- **Para qué:** estado de publicación del conteo (uno por elección).
- **Por qué así:** `publication_status` con `SIN_PUBLICAR → PRELIMINAR → DEFINITIVO`. Preliminar y definitivo **comparten el mismo conteo**: solo cambia el estado, y por eso es una fila con fechas de publicación y no dos conjuntos de resultados.
- **Cumple:** §10 (estado explícito; mismo conteo; definitivo lleva a PUBLICADA). **RF:** 63–69. **UC:** 08, 09, 10, 26.

### 2.17 `results.result_line`
- **Para qué:** resultado consolidado por cargo, ámbito y candidatura (o blancos).
- **Por qué así:**
  - Guarda `scope` (NACIONAL / DEPARTAMENTAL / MUNICIPAL) y `scope_code`; `candidacy_id` nulo = votos en blanco.
  - `votes`, `total_ballots` y `percentage numeric(5,2)` ya calculados al escrutar: "dos decimales" y "sobre el total de papeletas aceptadas del ámbito, incluidos los blancos".
  - El escrutinio se materializa una vez (al cerrar) en lugar de recalcularse en cada consulta: las consultas son baratas y el resultado es estable e igual para preliminar y definitivo.
  - Presidencia se guarda en los tres ámbitos; alcaldía solo en municipal.
- **Cumple:** §10 completo, JSON y PDF desde la misma fuente. **RF:** 63–68. **UC:** 08, 26.
- **Ajuste recomendado:** falta un índice único para evitar duplicados al escrutar (ver H1).

### 2.18 `notifications.notification`
- **Para qué:** bitácora de correos y su estado de envío.
- **Por qué así:**
  - Columnas exactas del enunciado: destinatario, trámite (`process`), estado (`PENDIENTE/ENVIADA/FALLIDA`), intentos, fecha.
  - `process_ref` es referencia lógica al trámite, sin FK (otro módulo).
  - Se guarda `subject`, `body` y `reason` para que el mensaje "indique trámite, estado y motivo" y se pueda verificar en la demo.
  - Es una tabla del módulo `notifications`, no del trámite: así un fallo de envío no puede revertir un trámite.
- **Cumple:** "Notificaciones por correo electrónico", Figura 4. **RF:** 40, 47, 73–77. **UC:** 28.
- **Privacidad:** el cuerpo del correo de empadronamiento incluye centro y mesa, **nunca** preferencias de voto.

### 2.19 `files.stored_file`
- **Para qué:** metadatos y referencia a objetos en el servicio externo.
- **Por qué así:**
  - Solo `bucket`, `object_key`, nombre, tipo, tamaño, visibilidad y dueño. El binario nunca toca disco del backend ni la BD.
  - `UNIQUE (bucket, object_key)`.
  - `content_type` y `size_bytes` evidencian la validación de tipo y tamaño.
  - `owner_ref` permite autorizar la descarga de documentos privados.
- **Cumple:** "Gestión de archivos" (referencias y metadatos, privados no públicos); §4 y §5 (logo/foto públicos al aprobar, documentos privados). **RF:** 29, 35, 78–81. **UC:** 14, 16, 27.
- **Ajuste recomendado:** agregar `kind` (ver H2).

---

## 3. Matriz RF → tablas

"Sin tabla" significa que se cumple con lógica de aplicación, adapters o configuración, no con almacenamiento (ver sección 5).

| RF | Tabla(s) / mecanismo |
|---|---|
| RF-01, 02 | `identity.account` (`cui` UNIQUE); validación con RENAP (adapter) |
| RF-03, 05, 06, 07 | `identity.account` (`password_hash`, `role`); representante derivado de `parties.party` |
| RF-04 | `identity.account` (carga al arrancar desde configuración) |
| RF-08, 10 | `elections.election` (CHECK de orden de plazos) |
| RF-09 | índice único parcial en `elections.election` |
| RF-11 | `election` + `candidacies.ballot_entry` + validaciones vía puertos a `candidacies` y `venues` |
| RF-12, 13, 14, 15 | `elections.election.state` + `version`; lógica de transición |
| RF-16 | `timestamptz` + `Clock` (sin tabla) |
| RF-17 | `elections.election` |
| RF-18, 19, 20 | `venues.center`, `venues.voting_table` (capacidad = suma de mesas, calculada) |
| RF-21 | `venues.center` + consulta interna a `candidacies` (regla en UseCase) |
| RF-22 | `voting_table.occupied` / `capacity` |
| RF-23 | `voting_table` (UPDATE condicional + CHECK) |
| RF-24, 27 | `parties.party` |
| RF-25, 26 | índices únicos parciales de `parties.party` |
| RF-28 | `parties.party` (edición en sitio en OBSERVADO) + `party_review` |
| RF-29 | `parties.party` + `files.stored_file` |
| RF-30, 31, 32, 33, 34 | `candidacies.candidacy` (CHECK, índices parciales); RENAP y reglas cruzadas en UseCase |
| RF-35 | `candidacy` + `files.stored_file` |
| RF-36 | `candidacy` + `candidacy_review` |
| RF-37, 38 | `party`/`candidacy` (`status`) + tablas `*_review` |
| RF-39 | `party_review`, `candidacy_review` |
| RF-40, 47, 73–77 | `notifications.notification` |
| RF-41, 43, 46, 48 | `registration.voter_registration` (UNIQUE, snapshot) |
| RF-42, 49, 50, 51, 52 | RENAP (adapter), `renap.*` para catálogos; sin escritura parcial (transacción) |
| RF-44, 45 | `voting_table.occupied` + `voter_registration` en una transacción |
| RF-53 | `renap.department`, `renap.municipality` |
| RF-54 | `candidacies.ballot_entry` + `registration.voter_registration` (municipio asignado) |
| RF-55, 56 | `voting.selection` (PK, CHECK) + estado de `election` |
| RF-57, 58 | PK de `voting.participation` + misma transacción con `ballot`/`selection` |
| RF-59 | esquema de `voting.*` sin columnas que enlacen |
| RF-60 | `voting.ballot`/`selection` (sin endpoints de edición; trigger opcional) |
| RF-61, 62 | `registration` (empadronados) + `voting.ballot`/`participation` (papeletas) + `renap.municipality` |
| RF-63–69 | `results.election_result`, `results.result_line` |
| RF-70, 72 | `parties.party`, `candidacies.candidacy` (filtros por estado, cargo, municipio) |
| RF-71 | `registration.voter_registration` + `venues.*` |
| RF-78–81 | `files.stored_file` + servicio externo |
| RF-82 | migraciones `db/demo` (sin tabla propia) |

Resultado: **82 de 82 RF tienen un mecanismo asignado.** Los que dependen de reglas entre módulos (RF-21, RF-31, RF-32, RF-33) quedan validados en el UseCase, no en la BD (ver H11).

## 4. Matriz casos de uso → tablas

| UC | Lee | Escribe |
|---|---|---|
| UC-01 Registrar cuenta | `identity.account` | `identity.account` |
| UC-02 Login | `identity.account` | — |
| UC-03 Precargar staff | `identity.account` | `identity.account` |
| UC-04, 05 Crear / modificar elección | `elections.election` | `elections.election` |
| UC-06 Programar | `election`, `parties.party`, `candidacies.candidacy`, `venues.*` | `election`, `candidacies.ballot_entry` |
| UC-07 Abrir | `election` | `election` |
| UC-08 Cerrar y escrutar | `election`, `voting.ballot`, `voting.selection`, `renap.municipality` | `election`, `results.election_result`, `results.result_line` |
| UC-09, 10 Publicar | `results.election_result` | `election_result`, `election` |
| UC-11, 12 Centros y mesas | `renap.*`, `candidacies.candidacy` | `venues.center`, `venues.voting_table` |
| UC-13 Ocupación | `venues.*`, `registration.voter_registration` | — |
| UC-14 Registrar partido | `election`, `parties.party` | `party`, `party_review`, `files.stored_file` |
| UC-15 Corregir partido | `party` | `party`, `party_review` |
| UC-16 Registrar candidatura | `party`, `candidacy`, `renap` (adapter) | `candidacy`, `candidacy_review`, `files.stored_file` |
| UC-17 Corregir candidatura | `candidacy` | `candidacy`, `candidacy_review` |
| UC-18 Revisar | `party` / `candidacy` | `party` / `candidacy`, `*_review`, `notifications.notification` |
| UC-19 Historial | `*_review` | — |
| UC-20 Consultar partidos y candidaturas | `party`, `candidacy` | — |
| UC-21 Empadronarse | `election`, `voting_table`, `renap` (adapter) | `voting_table.occupied`, `voter_registration`, `notification` |
| UC-22 Mi empadronamiento | `voter_registration`, `venues.*` | — |
| UC-23 Mi papeleta | `voter_registration`, `candidacies.ballot_entry` | — |
| UC-24 Votar | `election`, `voter_registration`, `ballot_entry` | `voting.participation`, `voting.ballot`, `voting.selection` |
| UC-25 Participación | `voter_registration`, `voting.ballot`/`participation`, `renap.municipality` | — |
| UC-26 Resultados | `results.*` | — |
| UC-27 Archivos | `files.stored_file`, `party`/`candidacy` (estado) | `files.stored_file` |
| UC-28 Notificación | `notifications.notification` | `notification` |
| UC-29 Padrón y reportes | `voter_registration`, `venues.*` | — |

Resultado: **los 29 casos de uso tienen todas las tablas que necesitan** y ninguno exige leer una tabla fuera de su módulo sin pasar por la API pública.

## 5. Matriz enunciado → mecanismo

| Sección | Regla clave | Dónde se garantiza |
|---|---|---|
| §1 | Una cuenta por CUI; representante no manual | `account.cui` UNIQUE; representante = `party.representative_cui` |
| §1 | Visibilidad (público / propio / revisor / admin) | Autorización en endpoints; la BD solo ofrece los filtros por estado y dueño |
| §2 | Orden de plazos; una elección activa; estado inicial | CHECK de fechas; índice único parcial; `state` por defecto |
| §2 | Transiciones manuales con condiciones | Lógica de dominio + `version` |
| §2 | Congelar papeleta y estructura | `ballot_entry`; centros/mesas solo editables en CONFIGURACION (UseCase) |
| §3 | Códigos únicos; capacidad > 0; sin sobrecupo concurrente | UNIQUE, CHECK, UPDATE condicional |
| §4 | Unicidad nombre/siglas/representante entre activos | Índices únicos parciales con normalización |
| §4 | Historial de revisiones | `party_review`, `candidacy_review` |
| §5 | Límites por partido, persona única, municipio según cargo | CHECK + 3 índices parciales |
| §6 | Un empadronamiento; snapshot; todo o nada | UNIQUE + snapshot + transacción única |
| §7 | RENAP: duplicados, vigencia, errores, datos personales | Catálogos con PK y `synced_at`; sin nombres; sin escritura parcial |
| §8 | Una papeleta por ciudadano; separación participación/papeleta | PK de `participation`; sin enlace entre tablas |
| §9 | Participación pública sin autenticar, sin preferencias previas | Consulta agregada de `registration` y `voting`; sin leer `selection` |
| §10 | Mismo conteo preliminar/definitivo; 2 decimales; blancos | `election_result` + `result_line.percentage numeric(5,2)` |
| Integraciones | Notificación con destinatario, trámite, estado, intentos, fecha | `notification` |
| Integraciones | Archivos: solo referencias y metadatos | `stored_file` |
| §12 | Restricciones de integridad verificables; propiedad por módulo | Constraints + esquemas internos agrupados bajo los cuatro módulos |
| §13 | Datos mínimos y solicitudes pendientes/observadas/rechazadas | Migraciones `demo` sobre `party` y `candidacy` |

## 6. Hallazgos y ajustes recomendados

Al revisar el modelo contra el enunciado no encontré ningún requisito sin cobertura, pero sí puntos débiles o mejorables. Están ordenados por importancia.

| # | Hallazgo | Riesgo | Ajuste |
|---|---|---|---|
| H1 | `results.result_line` no tiene restricción de unicidad | Un escrutinio repetido o con error podría duplicar líneas | Índice único sobre `(election_id, position, scope, COALESCE(scope_code,''), COALESCE(candidacy_id, '00000000-0000-0000-0000-000000000000'))` y escrutar con `DELETE` + `INSERT` en la misma transacción |
| H2 | `files.visibility` es fija, pero el logo y la foto solo son públicos **después de aprobar** | Se podría interpretar que un logo `PUBLIC` ya es visible aunque el partido esté PENDIENTE | Agregar `kind` (`LOGO`, `PHOTO`, `PARTY_DOC`, `LEGAL_DOC`). Acceso público efectivo = `kind` público **y** estado de la solicitud = APROBADO, comprobado en el endpoint |
| H3 | Falta un índice de apoyo para el escrutinio | Escrutinio lento con muchas papeletas | Índices `voting.ballot (election_id, municipality_code)` y `voting.selection (candidacy_id)` |
| H4 | `registration.center_id` duplica información derivable de `table_id` | Posible inconsistencia | Aceptable: se justifica por reportes; asegurar que se escriba solo en el empadronamiento. Si el tiempo aprieta, eliminarla |
| H5 | `candidacies.ballot_entry` es derivable | Código extra | Mantener si hay tiempo (claridad); recortable |
| H6 | `renap.citizen_cache` guarda fecha de nacimiento | Contradice minimización de datos | No crearla por defecto; si se crea, TTL corto y documentar |
| H7 | Los diagramas del chat omiten columnas (p. ej. `reason` en `notification`) | Confusión al implementar | Usar `08` como referencia canónica |
| H8 | "Solicitudes excluidas al programar" no tiene columna | Parece un hueco | No lo es: tras PROGRAMADA no hay más revisiones, así que cualquier PENDIENTE u OBSERVADO queda fuera por definición. Basta filtrar por `status = 'APROBADO'` y por el estado de la elección |
| H9 | `account.cui` puede quedar nulo en un ciudadano | Cuenta de ciudadano sin CUI | `CHECK (role <> 'CITIZEN' OR cui IS NOT NULL)` |
| H10 | La regla "una sola elección no publicada" depende de un índice sobre una expresión constante | Es válido en PostgreSQL, pero poco común | Probarlo en una migración temprana; plan B: `UNIQUE` sobre una columna booleana `is_active` |
| H11 | Reglas que cruzan módulos no tienen restricción en BD (candidato ≠ representante, `selection.candidacy_id` ∈ papeleta, `table_id` válido) | Integridad dependiente de la aplicación | Es el costo de no tener FK entre esquemas (C1). Mitigar con pruebas de integración y validar siempre dentro de la transacción |
| H12 | La papeleta enlaza mesa → municipio solo por `table_id` en `participation` y `municipality_code` en `ballot` | En un municipio con muy pocos votantes la anonimidad se debilita | Limitación inherente al ámbito municipal; documentarla en el manual |

## 7. Qué NO se guarda en tablas (y por qué está bien)

| Requisito | Dónde vive | Motivo |
|---|---|---|
| Cargos (presidencia y alcaldía) | Constante en el dominio | Fijos por enunciado |
| Permiso de representante | Derivado de `party.representative_cui` | Prohibido asignarlo manualmente |
| Capacidad del centro | Suma de mesas (consulta) | Evita inconsistencia |
| Reglas de visibilidad | Spring Security + UseCases | Son autorización, no datos |
| Plazos de corrección de solicitudes | Fechas de `elections.election` | No se duplican |
| Zona horaria | Aplicación (`Clock`, America/Guatemala) | La BD guarda `timestamptz` |
| Contraseñas de servicios externos | Variables de entorno | Nunca en Git ni en BD |
| Binarios (logos, fotos, PDF) | MinIO | El enunciado lo prohíbe en disco y BD |
| Resultados PDF | Se generan al vuelo desde `result_line` | Una sola fuente de verdad |

---

## 8. Conclusión

El modelo cubre los 82 RF, los 29 casos de uso y todas las secciones del enunciado. Las tres garantías más exigidas (cupo de mesa, una papeleta por ciudadano y unicidad de partido) descansan en restricciones de la base de datos y no solo en código, que es lo que verifican las tres pruebas de integración obligatorias.

Los puntos que conviene corregir antes de escribir las migraciones son **H1, H2, H3 y H9**. H4, H5 y H6 son decisiones de simplificación que puedes tomar según el tiempo.
