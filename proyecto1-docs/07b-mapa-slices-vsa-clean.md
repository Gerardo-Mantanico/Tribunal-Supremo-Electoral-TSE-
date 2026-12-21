# 07b · Mapa de slices (VSA) y capas (Clean) por módulo

`08b` justifica las **tablas** (arquitectura de datos del monolito modular). Este documento hace lo mismo para el **código**: qué módulo contiene cada capacidad/slice, qué capa Clean contiene cada pieza y qué tablas toca. Los nombres `identity`, `elections`, etc. son capacidades internas, no módulos públicos adicionales. La distribución objetivo adapta [`../docs/architecture.md`](../docs/architecture.md) al dominio electoral; sus nombres bancarios y ejemplos no se trasladan.

## Módulos de negocio y capacidades

| Módulo | Capacidades incluidas |
|---|---|
| `gestion` (`gestion-electoral`) | `elections`, `venues`, `parties`, `candidacies`, `review` |
| `electorado` | `identity`, `renap`, `registration` |
| `voting` | `voting` |
| `results` | `results` |

`files`, `notifications` y `shared` son adaptadores/soporte bajo `platform`,
no módulos de negocio. El mapa funcional de slices se conserva; la estructura
de paquetes objetivo sitúa contratos y puertos en `core`, y cada slice en
`usecases/<capacidad>/<caso>/{core,http}`.

## 1. Qué resuelve cada estilo

| Estilo | Se materializa en | Afecta a las tablas |
|---|---|---|
| **Monolito modular** | Cuatro módulos (`<modulo>/core/moduleapi` público); esquemas internos por capacidad; eventos entre módulos; verificación con ArchUnit | **Sí**: propiedad por módulo y sin FK entre esquemas |
| **Clean Architecture / hexagonal** | Paquetes `domain`, `core`, `usecases` e `infrastructure`; dependencias hacia el núcleo | No: solo decide dónde vive cada clase |
| **VSA** | Un paquete por caso de uso dentro de `usecases/<capacidad>/` | No: un slice usa las tablas de **su** módulo |
| **Command / Query + REPR** | Command/Query → UseCase → Result; HTTP Request → Endpoint → Response | No |

Consecuencia práctica: **el modelo de tablas de `08` y `08b` no cambia** por usar VSA o Clean. Lo que sí cambia es cómo se accede a ellas (sección 4). Solo `gestion.core.moduleapi`, `electorado.core.moduleapi`, `voting.core.moduleapi` y `results.core.moduleapi` cruzan límites modulares. La colaboración entre capacidades hermanas usa dominio/puertos internos, no APIs públicas de capacidad.

## 2. Plantilla de un slice

```
<modulo>/usecases/<capacidad>/<caso_de_uso>/
   core/
      <Caso>Command.java o <Caso>Query.java
      <Caso>UseCase.java
      <Caso>Result.java o modelo de lectura
      puertos exclusivos de este slice (si aplica)
   http/
      <Caso>Endpoint.java
      <Caso>Request.java
      <Caso>Response.java
      <Caso>WebMapper.java (si hace falta)
```

| Pieza | Capa Clean | Puede depender de |
|---|---|---|
| `Endpoint`, `Request`, `Response`, `WebMapper` | Interfaz / adaptador de entrada | UseCase, tipos Spring Web |
| `Command`, `Query`, `UseCase`, `Result` | Aplicación (casos de uso) | `domain`, puertos, `core.moduleapi` de otros módulos |
| Agregados y reglas | Dominio | Java puro |
| Puertos de salida | Núcleo (`core/port/out` o core del slice) | Tipos del dominio/núcleo, nunca detalles técnicos |
| Adaptadores y entidades JPA | Infraestructura | Implementa puertos; mapea a dominio/readmodels |

## 3. Slices por módulo

Notación: las referencias `API <capacidad>` en estas filas identifican la
interacción funcional del mapa previo, no un paquete API público por capacidad.
En la estructura objetivo, una llamada entre módulos usa el contrato de
`<modulo>/core/moduleapi`; una colaboración entre capacidades hermanas se
implementa con un puerto o servicio interno. **Evt** = evento publicado.
**Tablas** = tablas propias de la capacidad; otro módulo no las consulta
directamente.

### 3.1 `electorado.identity` (capacidad interna)
Dominio: `Account`, `Role`, puertos `AccountRepository`, `PasswordHasher`, `TokenIssuer`.
Infra: `AccountRepositoryAdapter`, `BCryptPasswordHasher`, `JwtTokenIssuer`, filtro JWT.

| Slice | UC | RF | Endpoint | Depende de | Tablas | Evt |
|---|---|---|---|---|---|---|
| `registeraccount` | 01 | 01, 02, 05 | `POST /api/auth/register` | API `renap.CitizenRegistry` | `identity.account` | — |
| `login` | 02 | 03, 06 | `POST /api/auth/login` | puertos propios | `identity.account` | — |
| `seedstaff` (arranque) | 03 | 04 | — (`ApplicationRunner`) | configuración externa | `identity.account` | — |

### 3.2 `electorado.renap` (capacidad interna)
Dominio: `Citizen` (snapshot), `Department`, `Municipality`; puertos `CitizenRegistry`, `TerritoryCatalog`.
Infra: `RenapRestClientAdapter` (timeouts, mapeo Problem Details → excepciones propias), repos de catálogo.

| Slice | UC | RF | Endpoint | Depende de | Tablas | Evt |
|---|---|---|---|---|---|---|
| `syncterritory` | (soporte 11) | 49, 52, 53 | arranque + `@Scheduled` (opcional `POST /api/admin/renap/sync`) | RENAP | `renap.department`, `renap.municipality` | — |
| *(contratos/puertos RENAP)* `findByCui`, `municipalityBelongsTo...` | (soporte 01, 16, 21) | 42, 49–51 | — | Adaptador RENAP / consumo interno de electorado | (ninguna, o `citizen_cache` si se crea) | — |

### 3.3 `gestion.elections` (capacidad interna)
Dominio: `Election` (agregado), `ElectionState`, `ElectionCalendar` (VO con el orden de plazos), puerto `ElectionRepository` y puerto de salida `ProgrammingPrecondition` (lo implementan `candidacies` y `venues`).

| Slice | UC | RF | Endpoint | Depende de | Tablas | Evt |
|---|---|---|---|---|---|---|
| `createelection` | 04 | 08, 09, 16 | `POST /api/elections` | — | `elections.election` | — |
| `updatedates` | 05 | 10 | `PUT /api/elections/{code}/dates` | — | `election` | — |
| `getelection` | — | 17 | `GET /api/elections/{code}` y `/api/public/elections/current` | — | `election` | — |
| `scheduleelection` | 06 | 11, 15 | `POST .../schedule` | puertos `ProgrammingPrecondition` (candidacies, venues); API `candidacies.freezeBallot` | `election` | `ElectionScheduled` |
| `openelection` | 07 | 12 | `POST .../open` | — | `election` | `ElectionOpened` |
| `closeelection` | 08 | 13 | `POST .../close` | — | `election` | `ElectionClosed` (escrutinio en la misma transacción) |
| *(transición a PUBLICADA)* | 10 | 14 | la dispara `results.publishfinal` vía API `elections.markPublished` | — | `election` | `ElectionPublished` |

### 3.4 `gestion.venues` (capacidad interna)
Dominio: `Center`, `VotingTable` (solo configuración; sin ocupación), puertos de repositorio.

| Slice | UC | RF | Endpoint | Depende de | Tablas | Evt |
|---|---|---|---|---|---|---|
| `managecenters` (crear, editar, eliminar) | 11 | 18, 20, 21 | `POST/PUT/DELETE /api/elections/{code}/centers` | API `elections` (estado), `renap.TerritoryCatalog`, API `candidacies` (regla de alcaldía) | `venues.center` | — |
| `managetables` | 12 | 19 | `POST/PUT/DELETE .../tables` | API `elections` | `venues.voting_table` | — |
| `listcenters` (configuración) | 13 | 18, 71 | `GET .../centers` | — | `center`, `voting_table` | — |
| *(servicio interno)* `VenueSnapshotApi.snapshot` | 06 (parte) | 11 | — (la invoca `elections.scheduleelection` hacia `registration`) | — | `center`, `voting_table` (solo lectura; la estructura queda congelada) | — |

### 3.5 `gestion.parties` (capacidad interna)
Dominio: `Party` (agregado), `PartyName`, `Acronym`; usa el dominio compartido de revisión (`shared.review`: `ReviewState`, `ReviewEntry`, `ReviewPolicy`).

| Slice | UC | RF | Endpoint | Depende de | Tablas | Evt |
|---|---|---|---|---|---|---|
| `registerparty` | 14 | 24–27, 29 | `POST /api/elections/{code}/parties` | API `elections`, API `files` | `parties.party`, `party_review` | `PartySubmitted` |
| `correctparty` | 15 | 28 | `PUT /api/parties/{id}` | API `elections`, `files` | `party`, `party_review` | `PartySubmitted` |
| `reviewparty` | 18 | 37, 38, 40 | `POST /api/parties/{id}/review` | API `elections` | `party`, `party_review` | `ReviewCompleted` |
| `getparty` (con historial) | 19 | 39 | `GET /api/parties/{id}` | API `files` | `party`, `party_review` | — |
| `listparties` / `listpublicparties` | 20 | 70, 72 | `GET /api/parties`, `GET /api/public/.../parties` | — | `party` (consulta directa) | — |

### 3.6 `gestion.candidacies` (capacidad interna)
Dominio: `Candidacy`, `Position`; mismas reglas de revisión; puertos `CandidacyRepository`, `BallotFreezer`.

| Slice | UC | RF | Endpoint | Depende de | Tablas | Evt |
|---|---|---|---|---|---|---|
| `registercandidacy` | 16 | 30–35 | `POST /api/elections/{code}/candidacies` | API `elections`, `parties`, `venues`, `renap`, `files` | `candidacies.candidacy`, `candidacy_review` | `CandidacySubmitted` |
| `correctcandidacy` | 17 | 36 | `PUT /api/candidacies/{id}` | igual | `candidacy`, `candidacy_review` | — |
| `reviewcandidacy` | 18 | 37, 38, 40 | `POST /api/candidacies/{id}/review` | API `elections` | `candidacy`, `candidacy_review` | `ReviewCompleted` |
| `getcandidacy` | 19 | 39 | `GET /api/candidacies/{id}` | API `files` | `candidacy`, `candidacy_review` | — |
| `listcandidacies` / `listpubliccandidacies` | 20 | 70, 72 | `GET /api/candidacies`, `GET /api/public/.../candidacies` | — | `candidacy` | — |
| `freezeballot` (interno) | 06 (parte) | 11 | — (lo invoca `elections.scheduleelection`) | — | `candidacies.ballot_entry` | — |
| *(servicio interno)* `BallotApi.ballotFor` | 23 (parte) | 54 | — (lo invoca `voting`) | — | `ballot_entry` | — |

### 3.7 `electorado.registration` (capacidad interna)
Dominio: `VoterRegistration`, `TableSlot` (copia congelada de las mesas + ocupación), `SeatAllocationPolicy` (criterio de ADR-004), `EligibilityPolicy` (edad ≥ 18 a la fecha de inicio, habilitación).

| Slice | UC | RF | Endpoint | Depende de | Tablas | Evt |
|---|---|---|---|---|---|---|
| `registervoter` | 21 | 41–47 | `POST /api/elections/{code}/registration` | API `elections`, `renap.CitizenRegistry`, `SeatAllocationPolicy` propia | `registration.voter_registration` (+ `registration.table_slot`, mismo esquema) | `VoterRegistered` |
| `getmyregistration` | 22 | 48 | `GET .../registration/me` | API `venues` (datos del centro) | `voter_registration` | — |
| `listvoters` | 29 | 71 | `GET .../voters` | — | `voter_registration` (consulta directa) | — |
| `occupancyreport` / `tableavailability` | 13, 29 | 22, 71 | `GET .../occupancy`, `GET .../tables/availability` | — | `table_slot`, `voter_registration` (todo en el mismo esquema) | — |
| `initializeslots` (listener de `ElectionScheduled`) | 06 (parte) | 11, 22 | — | API `venues.VenueSnapshotApi` | `table_slot` | — |

### 3.8 `voting`
Dominio: `Ballot`, `Selection`, `VotePolicy` (una opción por cargo), `Participation`.

| Slice | UC | RF | Endpoint | Depende de | Tablas | Evt |
|---|---|---|---|---|---|---|
| `getballot` | 23 | 54 | `GET .../ballot` | API `registration.findAssignment`, API `candidacies.ballotFor`, API `elections` | (lectura de otros módulos vía API) | — |
| `castvote` | 24 | 55–60 | `POST .../vote` | API `elections`, `registration`, `candidacies` | `voting.participation`, `ballot`, `selection` (una transacción) | **sin selecciones ni ids de papeleta** |

### 3.9 `results`
Dominio: `Tally` (escrutinio), `ElectionResult`, `ResultLine`, `PublicationStatus`.

| Slice | UC | RF | Endpoint | Depende de | Tablas | Evt |
|---|---|---|---|---|---|---|
| `tally` (listener) | 08 | 63, 65–67 | — (escucha `ElectionClosed`, misma transacción) | API `voting.BallotCountApi`, `registration`, `renap.TerritoryCatalog` | `results.election_result`, `result_line` | — |
| `publishpreliminary` | 09 | 64 | `POST .../results/preliminary/publish` | API `elections` | `election_result` | — |
| `publishfinal` | 10 | 14, 64 | `POST .../results/final/publish` | API `elections.markPublished` | `election_result` | `ResultsPublished` |
| `getparticipation` | 25 | 61, 62 | `GET /api/public/.../participation` | API `registration`, `voting` | (lectura vía API) | — |
| `getpreliminary` | 26 | 69 | `GET /api/public/.../results/preliminary` | — | `election_result`, `result_line` | — |
| `getfinal` (JSON / PDF) | 26 | 68 | `GET /api/public/.../results/final` | — | `result_line` | — |

### 3.10 `platform.notifications` (soporte técnico)
Dominio: `Notification`, `NotificationStatus`; puertos `NotificationRepository`, `MailSender`.

| Slice | UC | RF | Disparador | Tablas | Nota |
|---|---|---|---|---|---|
| `onreviewcompleted` | 28 | 40, 73–76 | evento `ReviewCompleted` | `notifications.notification` | Crea PENDIENTE y envía tras el commit; un fallo → FALLIDA, nunca revierte el trámite |
| `onvoterregistered` | 28 | 47, 73–76 | evento `VoterRegistered` | `notification` | Solo centro y mesa; sin datos de voto |
| `listnotifications` | — | 74, 76 | `GET /api/notifications` (admin) | `notification` | Evidencia para la demo |
| `retryfailed` (opcional) | 28 | 77 | `@Scheduled` | `notification` | P2 |

### 3.11 `platform.files` (soporte técnico)
Dominio: `StoredFile`, `FilePolicy` (tamaño, tipo por contenido); puerto `FileStoragePort`.

| Slice | UC | RF | Endpoint | Depende de | Tablas |
|---|---|---|---|---|---|
| `storefile` (interno, `FileStoragePort.store`) | 14, 16, 27 | 78, 79 | — (lo invocan `registerparty` y `registercandidacy`) | MinIO | `files.stored_file` |
| `downloadfile` | 27 | 80, 81 | `GET /api/files/{id}` | API `parties` / `candidacies` (estado y dueño) | `stored_file` |

## 4. Cómo conviven VSA y el acceso a datos

| Tipo de slice | Cómo accede a las tablas | Por qué |
|---|---|---|
| **Comando** (crea o cambia estado: registrar, revisar, votar, empadronar, transiciones) | Carga/guarda el **agregado** por el puerto `*Repository` del dominio (JPA en el adapter) | Las invariantes viven en el agregado; el slice no se salta el dominio |
| **Consulta** (listados, reportes, públicos) | Proyección directa (`JdbcClient` o consulta JPA con DTO) **dentro del slice**, sobre las tablas de **su** módulo | Evita cargar agregados para leer; es un CQRS ligero y encaja con VSA |
| **Consulta que necesita datos de otro módulo** | A través del `core.moduleapi` del módulo propietario (nunca join entre esquemas) | Propiedad de datos por módulo |

Esto responde a la duda típica "¿un slice puede hacer su propio SQL?": sí, si es de lectura y sobre tablas de su propio módulo.

## 5. Dos recorridos completos

### 5.1 UC-21 Empadronarse (comando con varias capas y módulos)
```
POST /api/elections/{code}/registration
 └─ RegisterVoterEndpoint (usecases/registration/registervoter/http) ← valida y delega
   └─ RegisterVoterUseCase @Transactional
         ├─ ElectionQueryApi.requireState(PROGRAMADA, antes del límite)     [api de elections]
         ├─ CitizenRegistry.findByCui(cui)                                  [api de renap → adapter HTTP]
         ├─ EligibilityPolicy.check(ciudadano, inicioJornada)               [dominio de registration]
         ├─ TableSlotRepository.reserve(electionId, municipio)              [propio: UPDATE condicional en registration.table_slot]
         ├─ VoterRegistrationRepository.save(...)                           [puerto de dominio → adapter JPA]
         └─ events.publish(VoterRegistered)                                 [AFTER_COMMIT → notifications]
Tablas: registration.table_slot (occupied+1) y registration.voter_registration → mismo esquema, un solo commit
```

### 5.2 UC-24 Emitir voto (privacidad)
```
POST /api/elections/{code}/vote
 └─ CastVoteEndpoint → CastVoteUseCase @Transactional
     ├─ ElectionQueryApi.requireOpen(...)
     ├─ RegistrationQueryApi.findAssignment(cui, electionId)    → municipio y mesa
     ├─ BallotApi.ballotFor(electionId, municipio)              → candidaturas válidas
     ├─ VotePolicy.validate(selecciones, papeleta)              [dominio: una por cargo, sin nulo]
     ├─ participationRepo.insert(election, cui, mesa, fecha)    → PK viola ⇒ 409
     └─ ballotRepo.save(Ballot(uuidAleatorio, election, municipio, selecciones))
Evento y logs: sin selecciones, sin id de papeleta, sin CUI junto al voto
```

## 6. Reglas arquitectónicas que se verifican automáticamente

| Regla | Herramienta |
|---|---|
| `domain` no importa Spring, JPA, `usecases` ni `infrastructure` | ArchUnit |
| `usecases/*/core` no importa HTTP ni `infrastructure` | ArchUnit |
| Un módulo solo importa `core.moduleapi` de otro módulo | ArchUnit / Spring Modulith `verify()` |
| Un slice no importa directamente a otro slice | ArchUnit (`slices().matching("..usecases.(*)..").should().notDependOnEachOther()`) |
| Sin ciclos entre los cuatro módulos | ArchUnit sobre `gestion`, `electorado`, `voting`, `results` |
| Ningún `Endpoint` accede a un repositorio | ArchUnit |

## 7. Pruebas por slice (cómo se alinean con VSA)

| Nivel | Qué se prueba | Ubicación |
|---|---|---|
| Unitaria del dominio | Invariantes del agregado y políticas | `domain` |
| Unitaria del UseCase | Orquestación con puertos simulados (Mockito) | test de la capa `core` del slice |
| API del slice | `@WebMvcTest` del `Endpoint`: validación, 401/403, Problem Details | test de la capa `http` del slice |
| Integración | UseCase real + PostgreSQL (Testcontainers): concurrencia y restricciones | `src/test/.../integration` |

## 8. Cuadro resumen: slices por módulo

| Módulo | Capacidades (slices detallados arriba) | Total UC cubiertos |
|---|---|---|---|
| gestion | `elections`, `venues`, `parties`, `candidacies`, `review` | 04–08, 10–20, 06 (parte) |
| electorado | `identity`, `renap`, `registration` | 01–03, 13, 21, 22, 29 |
| voting | `voting` | 23, 24 |
| results | `results` | 08–10, 25, 26 |
| platform (soporte; no módulo de negocio) | `files`, `notifications`, `shared` | 27, 28 |

**Nota:** el componente de revisión compartido (`ReviewState`, `ReviewEntry`, `ReviewPolicy`) queda como paquete de dominio puro `gestion.review`, sin tablas propias (las capacidades `parties` y `candidacies` guardan su estado e historial). Es la opción simple y coherente con ADR-001.
