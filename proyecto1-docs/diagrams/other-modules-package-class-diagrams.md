# Mapa actual de paquetes y clases por capacidad

Este documento continúa el diagrama actual de `identity` y registra el punto
de partida de las capacidades antes de reorganizar los paquetes. Los árboles
son una vista lógica/actual, no la estructura objetivo. Esta última agrupa las
capacidades dentro de los cuatro módulos y organiza los slices como
`<modulo>/usecases/<capacidad>/<caso>/{core,http}`; los contratos entre
módulos van en `<modulo>/core/moduleapi`. Ver
[`07-arquitectura.md`](../07-arquitectura.md) y
[`13-plan-de-implementacion.md`](../13-plan-de-implementacion.md).

Los paquetes `renap`, `elections`, `venues`, `parties`, `candidacies` y
`registration` son capacidades internas de solo dos módulos (`electorado` y
`gestion`); `voting` y `results` son los otros dos módulos de negocio.
`notifications` y `files` son soporte técnico en `platform`, no módulos de
negocio. Cada comentario indica la responsabilidad principal del paquete o de
la clase.

## `renap`

```text
TSE.GT.renap/                                # Catálogos y validación ciudadana
├── api/
│   ├── CitizenRegistry.java                 # Consulta de ciudadanos por CUI
│   └── TerritoryCatalog.java                # Consulta de departamentos y municipios
├── domain/
│   ├── Citizen.java                          # Snapshot mínimo del ciudadano
│   ├── Department.java                       # Departamento territorial
│   └── Municipality.java                     # Municipio territorial
├── features/
│   └── syncterritory/
│       └── SyncTerritoryRunner.java          # Sincroniza catálogos desde RENAP
└── infrastructure/
    ├── RenapRestClientAdapter.java           # Cliente HTTP para ciudadanos
    ├── TerritoryCatalogAdapter.java         # Adaptador de catálogos
    └── persistence/
        ├── DepartmentJpaEntity.java          # Mapea renap.department
        ├── MunicipalityJpaEntity.java        # Mapea renap.municipality
        └── TerritoryRepository.java          # Persistencia de catálogos
```

## `elections`

```text
TSE.GT.elections/                             # Calendario y estados electorales
├── api/
│   ├── ElectionQueryApi.java                 # Consulta pública para otros módulos
│   ├── ElectionStateApi.java                 # Verifica estados y fechas
│   └── ElectionEvents.java                   # Eventos de transición electoral
├── domain/
│   ├── Election.java                          # Agregado principal de la elección
│   ├── ElectionState.java                    # CONFIGURACION hasta PUBLICADA
│   ├── ElectionCalendar.java                 # Valida el orden de fechas
│   ├── ElectionRepository.java               # Puerto de persistencia
│   └── ProgrammingPrecondition.java          # Puerto para validar programación
├── features/
│   ├── createelection/                       # Crea una elección
│   │   ├── CreateElectionEndpoint.java       # POST /api/elections
│   │   ├── CreateElectionRequest.java        # Datos de la elección
│   │   ├── CreateElectionResponse.java       # Elección creada
│   │   └── CreateElectionHandler.java        # Orquesta la creación
│   ├── updatedates/                          # Modifica fechas en configuración
│   │   ├── UpdateDatesEndpoint.java          # PUT de fechas
│   │   ├── UpdateDatesRequest.java            # Nuevas fechas
│   │   ├── UpdateDatesResponse.java           # Elección actualizada
│   │   └── UpdateDatesHandler.java            # Valida calendario y estado
│   ├── getelection/                          # Consulta una elección
│   │   ├── GetElectionEndpoint.java          # GET de elección
│   │   ├── GetElectionResponse.java           # Resumen de elección
│   │   └── GetElectionHandler.java            # Ejecuta la consulta
│   ├── scheduleelection/                     # Programa y congela estructura
│   │   └── ScheduleElectionHandler.java       # Coordina precondiciones
│   ├── openelection/                         # Abre la votación
│   │   └── OpenElectionHandler.java           # Transición a ABIERTA
│   └── closeelection/                        # Cierra y dispara escrutinio
│       └── CloseElectionHandler.java          # Transición a CERRADA
└── infrastructure/
    ├── persistence/
    │   ├── ElectionJpaEntity.java             # Mapea elections.election
    │   ├── ElectionJpaRepository.java        # Repositorio Spring Data
    │   └── ElectionRepositoryAdapter.java    # Implementa el puerto
    └── ElectionQueryApiImpl.java             # Implementa APIs públicas
```

## `venues`

```text
TSE.GT.venues/                                # Centros y mesas electorales
├── api/
│   ├── VenueSnapshotApi.java                 # Expone centros y mesas congelados
│   └── VenueQueryApi.java                    # Consulta centros y disponibilidad
├── domain/
│   ├── Center.java                           # Agregado de centro electoral
│   ├── VotingTable.java                      # Mesa y capacidad configurada
│   ├── CenterRepository.java                 # Puerto de centros
│   └── VotingTableRepository.java            # Puerto de mesas
├── features/
│   ├── managecenters/                        # Crear, editar y eliminar centros
│   │   ├── ManageCentersEndpoint.java        # Endpoints de centros
│   │   ├── ManageCenterRequest.java          # Datos del centro
│   │   └── ManageCentersHandler.java         # Reglas de configuración
│   ├── managetables/                         # Crear, editar y eliminar mesas
│   │   ├── ManageTablesEndpoint.java         # Endpoints de mesas
│   │   ├── ManageTableRequest.java           # Capacidad y código
│   │   └── ManageTablesHandler.java          # Valida capacidad y estado
│   └── listcenters/                          # Consulta centros y mesas
│       ├── ListCentersEndpoint.java          # Consulta paginada
│       └── ListCentersHandler.java            # Proyección de lectura
└── infrastructure/
    ├── persistence/
    │   ├── CenterJpaEntity.java              # Mapea venues.center
    │   ├── VotingTableJpaEntity.java         # Mapea venues.voting_table
    │   ├── CenterJpaRepository.java          # Repositorio de centros
    │   └── VotingTableJpaRepository.java     # Repositorio de mesas
    └── VenueSnapshotApiImpl.java             # Implementa snapshot público
```

## `parties`

```text
TSE.GT.parties/                               # Registro de partidos políticos
├── api/
│   ├── PartyQueryApi.java                    # Consulta partidos por otros módulos
│   └── PartyEvents.java                      # Eventos del trámite
├── domain/
│   ├── Party.java                            # Agregado de partido
│   ├── PartyName.java                        # Nombre normalizado
│   ├── Acronym.java                          # Siglas normalizadas
│   ├── PartyRepository.java                  # Puerto de persistencia
│   └── PartyRules.java                       # Reglas propias del partido
├── features/
│   ├── registerparty/                        # Registra un partido
│   │   ├── RegisterPartyEndpoint.java        # POST de partido
│   │   ├── RegisterPartyRequest.java         # Datos y archivos recibidos
│   │   ├── RegisterPartyResponse.java        # Partido creado
│   │   └── RegisterPartyHandler.java         # Valida y persiste la solicitud
│   ├── correctparty/                         # Corrige una solicitud observada
│   │   ├── CorrectPartyEndpoint.java         # PUT de partido
│   │   ├── CorrectPartyRequest.java          # Datos corregidos
│   │   └── CorrectPartyHandler.java          # Verifica propiedad y estado
│   ├── reviewparty/                          # Aprueba, observa o rechaza
│   │   ├── ReviewPartyEndpoint.java          # POST de revisión
│   │   ├── ReviewPartyRequest.java           # Decisión y motivo
│   │   └── ReviewPartyHandler.java            # Cambia estado e historial
│   ├── getparty/                             # Consulta detalle e historial
│   │   ├── GetPartyEndpoint.java             # GET de partido
│   │   └── GetPartyHandler.java              # Devuelve detalle completo
│   └── listparties/                          # Listados privados y públicos
│       ├── ListPartiesEndpoint.java          # GET de partidos
│       └── ListPartiesHandler.java            # Filtra por estado y elección
└── infrastructure/
    ├── persistence/
    │   ├── PartyJpaEntity.java               # Mapea parties.party
    │   ├── PartyReviewJpaEntity.java         # Mapea parties.party_review
    │   ├── PartyJpaRepository.java           # Repositorio principal
    │   └── PartyRepositoryAdapter.java       # Implementa el puerto
    └── PartyQueryApiImpl.java                # Implementa consultas públicas
```

## `candidacies`

```text
TSE.GT.candidacies/                           # Registro de candidaturas
├── api/
│   ├── CandidacyQueryApi.java                # Consulta candidaturas aprobadas
│   ├── BallotApi.java                         # Obtiene papeleta congelada
│   └── CandidacyEvents.java                  # Eventos de candidatura
├── domain/
│   ├── Candidacy.java                        # Agregado de candidatura
│   ├── Position.java                         # PRESIDENCIA o ALCALDIA
│   ├── CandidacyRepository.java              # Puerto de persistencia
│   ├── BallotFreezer.java                    # Puerto para congelar papeleta
│   └── CandidacyRules.java                   # Reglas de elegibilidad
├── features/
│   ├── registercandidacy/                    # Registra una candidatura
│   │   ├── RegisterCandidacyEndpoint.java    # POST de candidatura
│   │   ├── RegisterCandidacyRequest.java     # Datos y documentos
│   │   └── RegisterCandidacyHandler.java     # Coordina validaciones
│   ├── correctcandidacy/                     # Corrige candidatura observada
│   │   ├── CorrectCandidacyEndpoint.java     # PUT de candidatura
│   │   └── CorrectCandidacyHandler.java      # Reenvía solicitud
│   ├── reviewcandidacy/                      # Revisa candidatura
│   │   ├── ReviewCandidacyEndpoint.java      # POST de revisión
│   │   └── ReviewCandidacyHandler.java       # Actualiza estado e historial
│   ├── getcandidacy/                         # Consulta candidatura e historial
│   │   └── GetCandidacyEndpoint.java         # GET de candidatura
│   ├── listcandidacies/                      # Listados públicos y privados
│   │   └── ListCandidaciesEndpoint.java      # GET de candidaturas
│   └── freezeballot/                         # Congela papeleta al programar
│       └── FreezeBallotHandler.java          # Copia candidaturas aprobadas
└── infrastructure/
    ├── persistence/
    │   ├── CandidacyJpaEntity.java           # Mapea candidacies.candidacy
    │   ├── CandidacyReviewJpaEntity.java     # Mapea candidacy_review
    │   ├── BallotEntryJpaEntity.java         # Mapea ballot_entry
    │   └── CandidacyRepositoryAdapter.java   # Implementa repositorios
    └── CandidacyQueryApiImpl.java            # Implementa BallotApi y consultas
```

## `registration`

```text
TSE.GT.registration/                          # Padrón y asignación de mesas
├── api/
│   ├── RegistrationQueryApi.java             # Consulta asignaciones y padrón
│   └── RegistrationEvents.java               # Evento VoterRegistered
├── domain/
│   ├── VoterRegistration.java                # Agregado de empadronamiento
│   ├── TableSlot.java                        # Cupo y ocupación de mesa
│   ├── SeatAllocationPolicy.java             # Criterio de asignación
│   ├── EligibilityPolicy.java                # Edad y habilitación
│   ├── VoterRegistrationRepository.java      # Puerto del padrón
│   └── TableSlotRepository.java              # Puerto de cupos
├── features/
│   ├── registervoter/                        # Empadrona y asigna mesa
│   │   ├── RegisterVoterEndpoint.java        # POST de empadronamiento
│   │   ├── RegisterVoterRequest.java         # CUI y elección
│   │   └── RegisterVoterHandler.java         # Transacción de cupo y padrón
│   ├── getmyregistration/                    # Consulta del ciudadano
│   │   ├── GetMyRegistrationEndpoint.java    # GET /registration/me
│   │   └── GetMyRegistrationHandler.java     # Devuelve centro y mesa
│   ├── listvoters/                           # Consulta administrativa
│   │   └── ListVotersEndpoint.java           # GET de empadronados
│   └── occupancyreport/                      # Reportes de ocupación
│       ├── OccupancyReportEndpoint.java      # Ocupación y disponibilidad
│       └── OccupancyReportHandler.java       # Proyecta datos del esquema
└── infrastructure/
    ├── persistence/
    │   ├── TableSlotJpaEntity.java           # Mapea registration.table_slot
    │   ├── VoterRegistrationJpaEntity.java  # Mapea voter_registration
    │   └── RegistrationRepositoryAdapter.java# Implementa los puertos
    └── RegistrationQueryApiImpl.java         # Implementa consultas públicas
```

## `voting`

```text
TSE.GT.voting/                                # Emisión y privacidad del voto
├── api/
│   ├── BallotCountApi.java                   # Conteo para resultados
│   └── VotingQueryApi.java                   # Consulta de participación
├── domain/
│   ├── Ballot.java                            # Papeleta emitida sin ciudadano
│   ├── Selection.java                         # Selección por cargo
│   ├── Participation.java                    # Registro de quién votó
│   ├── VotePolicy.java                       # Una opción válida por cargo
│   ├── BallotRepository.java                 # Puerto de papeletas
│   └── ParticipationRepository.java          # Puerto de participación
├── features/
│   ├── getballot/                            # Consulta de papeleta
│   │   ├── GetBallotEndpoint.java            # GET de papeleta
│   │   └── GetBallotHandler.java             # Consulta asignación y candidaturas
│   └── castvote/                             # Emite el voto
│       ├── CastVoteEndpoint.java             # POST de voto
│       ├── CastVoteRequest.java              # Selecciones recibidas
│       ├── CastVoteResponse.java             # Confirmación del voto
│       └── CastVoteHandler.java              # Transacción de participación y voto
└── infrastructure/
    ├── persistence/
    │   ├── ParticipationJpaEntity.java       # Mapea voting.participation
    │   ├── BallotJpaEntity.java              # Mapea voting.ballot
    │   ├── SelectionJpaEntity.java           # Mapea voting.selection
    │   └── VotingRepositoryAdapter.java      # Implementa repositorios
    └── VotingQueryApiImpl.java               # Conteos sin datos identificables
```

## `results`

```text
TSE.GT.results/                               # Escrutinio y publicación
├── api/
│   └── ResultsQueryApi.java                  # Consulta pública de resultados
├── domain/
│   ├── Tally.java                            # Cálculo del escrutinio
│   ├── ElectionResult.java                  # Estado del resultado
│   ├── ResultLine.java                       # Resultado por ámbito y candidatura
│   ├── PublicationStatus.java                # SIN_PUBLICAR, PRELIMINAR, DEFINITIVO
│   ├── ElectionResultRepository.java         # Puerto de resultados
│   └── TallyPolicy.java                      # Reglas de conteo y porcentajes
├── features/
│   ├── tally/                                # Escruta al cerrar la elección
│   │   └── TallyHandler.java                 # Lee voto y materializa resultados
│   ├── publishpreliminary/                   # Publica resultados preliminares
│   │   └── PublishPreliminaryHandler.java     # Cambia estado de publicación
│   ├── publishfinal/                         # Publica resultados definitivos
│   │   └── PublishFinalHandler.java           # Publica y marca elección
│   ├── getparticipation/                     # Consulta participación pública
│   │   └── GetParticipationEndpoint.java     # Devuelve estadísticas
│   ├── getpreliminary/                       # Consulta preliminares
│   │   └── GetPreliminaryEndpoint.java       # Devuelve JSON preliminar
│   └── getfinal/                             # Consulta resultados definitivos
│       ├── GetFinalEndpoint.java             # Devuelve JSON o PDF
│       └── ResultsPdfWriter.java             # Genera el reporte PDF
└── infrastructure/
    ├── persistence/
    │   ├── ElectionResultJpaEntity.java      # Mapea election_result
    │   ├── ResultLineJpaEntity.java          # Mapea result_line
    │   └── ResultsRepositoryAdapter.java     # Implementa persistencia
    └── ResultsQueryApiImpl.java              # Implementa consultas públicas
```

## `notifications`

```text
TSE.GT.notifications/                         # Correos y bitácora de envíos
├── api/
│   └── NotificationApi.java                  # Solicita notificaciones
├── domain/
│   ├── Notification.java                     # Mensaje y trámite asociado
│   ├── NotificationStatus.java               # PENDIENTE, ENVIADA o FALLIDA
│   ├── NotificationRepository.java           # Puerto de bitácora
│   └── MailSender.java                       # Puerto de correo
├── features/
│   ├── onreviewcompleted/                    # Reacciona a revisión completada
│   │   └── OnReviewCompletedHandler.java     # Crea y envía notificación
│   ├── onvoterregistered/                    # Reacciona a empadronamiento
│   │   └── OnVoterRegisteredHandler.java      # Envía centro y mesa
│   ├── listnotifications/                    # Consulta administrativa
│   │   ├── ListNotificationsEndpoint.java     # GET de notificaciones
│   │   └── ListNotificationsHandler.java      # Proyección de bitácora
│   └── retryfailed/                          # Reintentos opcionales
│       └── RetryFailedJob.java               # Reintenta envíos fallidos
└── infrastructure/
    ├── persistence/
    │   ├── NotificationJpaEntity.java        # Mapea notifications.notification
    │   └── NotificationRepositoryAdapter.java# Implementa el puerto
    ├── mail/
    │   └── SmtpMailSender.java               # Envía mediante SMTP/Mailpit
    └── NotificationApiImpl.java              # Implementa el contrato público
```

## `files`

```text
TSE.GT.files/                                 # Referencias a archivos externos
├── api/
│   └── FileStoragePort.java                  # Contrato para guardar y descargar
├── domain/
│   ├── StoredFile.java                       # Metadatos del archivo
│   ├── FilePolicy.java                       # Valida tamaño y tipo real
│   ├── FileVisibility.java                   # PUBLIC o PRIVATE
│   └── StoredFileRepository.java             # Puerto de metadatos
├── features/
│   ├── storefile/                            # Guarda archivos en MinIO
│   │   └── StoreFileHandler.java             # Valida y persiste referencia
│   └── downloadfile/                         # Descarga autorizada
│       ├── DownloadFileEndpoint.java         # GET /api/files/{id}
│       └── DownloadFileHandler.java           # Verifica visibilidad y dueño
└── infrastructure/
    ├── persistence/
    │   ├── StoredFileJpaEntity.java          # Mapea files.stored_file
    │   └── StoredFileRepositoryAdapter.java  # Persiste metadatos
    ├── storage/
    │   └── MinioFileStorageAdapter.java      # Guarda objetos en MinIO
    └── FileStoragePortImpl.java              # Implementa el puerto público
```

## Dependencias entre los cuatro módulos

```mermaid
flowchart LR
    gestion --> electorado
    electorado --> gestion_port["puertos definidos en electorado; implementados por gestion"]
    voting --> gestion
    voting --> electorado
    results --> gestion
    results --> electorado
    results --> voting
    gestion -. eventos post-commit .-> platform["platform.notifications"]
    electorado -. eventos post-commit .-> platform
    gestion_port["puerto de almacenamiento definido en gestion"] --> platform_files["platform.files (adaptador técnico)"]
```

La dependencia de compilación objetivo entre `gestion` y `electorado` apunta solo de
`gestion` hacia `electorado`: los puertos de contexto que requiere
`electorado.registration` se definen en `electorado` y los implementa un
adaptador de `gestion`. Las llamadas entre capacidades hermanas son internas al
módulo. En la estructura objetivo ningún módulo importa `domain`, casos de uso
ni `infrastructure` de otro módulo.
