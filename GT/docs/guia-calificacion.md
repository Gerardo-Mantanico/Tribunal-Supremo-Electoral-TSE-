# Guía para la calificación

Sigue el orden de `HojaCalificaciónP1`. Cada punto dice cuánto vale, **qué decir**, **dónde está** y, si se puede
mostrar en vivo, **cómo demostrarlo**.

- Los enlaces abren el archivo desde el IDE.
- «Paso 10b» es la solicitud con ese número en [`requests/electoral-flow.http`](../requests/electoral-flow.http).
- Antes de empezar, desde `GT/` y con Docker encendido: `./scripts/entorno-prueba.sh iniciar`

| Página | Dirección |
|---|---|
| Swagger | http://localhost:8080/api/v1/swagger-ui.html |
| Correos (Mailpit) | http://localhost:8025 |
| Archivos (MinIO) | http://localhost:9001 |

| # | Punto | Pts |
|:---:|---|:---:|
| | **Diseño y modularidad** | **23** |
| 1 | Diagramas: arquitectura, C4 de contexto y de contenedores | 4 |
| 2 | ADR de límites y ADR de servicios externos | 4 |
| 3 | Estrategia con RENAP, consistencia y privacidad del voto | 2 |
| 4 | Contextos como módulos, con invariantes y datos propios | 6 |
| 5 | Comunicación por API pública, sin ciclos ni repositorios ajenos | 7 |
| | **CA, VSA, REPR y API** | **20** |
| 6 | CA/HA: dependencias hacia adentro y servicios externos tras interfaces | 8 |
| 7 | VSA: código organizado por caso de uso | 5 |
| 8 | REPR: un endpoint por operación, con su solicitud y respuesta | 4 |
| 9 | Bean Validation y errores en Problem Details | 2 |
| 10 | OpenAPI y Swagger UI | 1 |
| | **Persistencia** | **8** |
| 11 | Diagrama de tablas y migraciones de Flyway | 4 |
| 12 | Restricciones, transacciones y consultas parametrizadas | 4 |
| | **Seguridad** | **8** |
| 13 | JWT, autorización por rol y por recurso, 401 y 403 | 6 |
| 14 | Contraseñas con hash y secretos fuera de Git | 2 |
| | **Funcionalidad: preparación electoral** | **11** |
| 15 | Autorregistro validado con RENAP e inicio de sesión | 2 |
| 16 | Calendario y transiciones de estado | 2 |
| 17 | Gestión de centros y mesas | 1 |
| 18 | Inscripción de partidos | 2 |
| 19 | Inscripción de candidaturas | 2 |
| 20 | Revisión: aprobar, observar, rechazar, corregir e historial | 2 |
| | **Funcionalidad: empadronamiento, jornada y resultados** | **10** |
| 21 | Empadronamiento: elegibilidad y mesa con capacidad | 3 |
| 22 | Voto: papeleta, voto único y privacidad | 3 |
| 23 | Resultados: escrutinio, publicación y PDF | 2 |
| 24 | Consultas: participación pública y reportes | 2 |
| | **Funcionalidad: integraciones externas** | **4** |
| 25 | RENAP: consumo y manejo de fallos | 2 |
| 26 | Correo: envío verificable y registro de notificaciones | 1 |
| 27 | Archivos: carga y descarga en un servicio externo | 1 |
| | **Testing** | **10** |
| 28 | Pruebas unitarias con cobertura mínima del 50 % | 4 |
| 29 | Pruebas de API con MockMvc | 2 |
| 30 | Tres pruebas de integración con Testcontainers | 4 |
| | **Operación y entrega** | **6** |
| 31 | Dockerfile, Docker Compose, Docker Hub y logs | 6 |
| | **Total** | **100** |

## Diseño y modularidad (23)

### 1. Diagramas: arquitectura, C4 de contexto y de contenedores (4 pts)

**Qué decir**

> «El diagrama de contexto muestra quién usa el sistema y sus tres servicios externos: RENAP, correo y archivos. El de
> contenedores muestra una sola API en Spring Boot con PostgreSQL. También incluí el de componentes, con los módulos y
> la dirección de sus dependencias.»

**Dónde está**

- C4 de contexto, contenedores y componentes: [`docs/c4.md`](c4.md)
- Arquitectura: [`docs/architecture.md`](architecture.md)

### 2. ADR de límites y ADR de servicios externos (4 pts)

**Qué decir**

> «Comparé un monolito en capas, microservicios y un monolito modular. Elegí el modular porque da límites claros sin el
> costo de la consistencia distribuida. Para correo elegí Mailpit y para archivos MinIO: se levantan con Compose y usan
> protocolos estándar, SMTP y S3, así que se pueden cambiar sin tocar el negocio.»

**Dónde está**

- Límites: [`docs/proyecto1-docs/adr/ADR-001-limites-de-modulos.md`](proyecto1-docs/adr/ADR-001-limites-de-modulos.md)
- Correo: [`docs/proyecto1-docs/adr/ADR-002-servicio-de-notificaciones.md`](proyecto1-docs/adr/ADR-002-servicio-de-notificaciones.md)
- Archivos: [`docs/proyecto1-docs/adr/ADR-003-servicio-de-archivos.md`](proyecto1-docs/adr/ADR-003-servicio-de-archivos.md)

### 3. Estrategia con RENAP, consistencia y privacidad del voto (2 pts)

**Qué decir**

> «La estrategia con RENAP es híbrida. Los departamentos y municipios se copian porque cambian poco; los ciudadanos se
> consultan en el momento para tener datos vigentes. En el voto, quién votó y qué se votó se guardan en tablas
> separadas, sin un dato que las una por persona, pero en la misma transacción.»

**Dónde está**

- Estrategia RENAP: [`docs/proyecto1-docs/adr/ADR-005-estrategia-integracion-renap.md`](proyecto1-docs/adr/ADR-005-estrategia-integracion-renap.md)
- Integraciones: [`docs/proyecto1-docs/09-integraciones-externas.md`](proyecto1-docs/09-integraciones-externas.md)
- Consistencia y privacidad: [`docs/proyecto1-docs/10-consistencia-y-privacidad-voto.md`](proyecto1-docs/10-consistencia-y-privacidad-voto.md)

### 4. Contextos como módulos, con invariantes y datos propios (6 pts)

**Qué decir**

> «Son cuatro módulos. `gestion` lleva elecciones, centros, partidos y candidaturas; `electorado`, cuentas y
> empadronamiento; `voting`, la papeleta y el voto; `results`, el escrutinio. Cada uno es dueño de sus esquemas en
> PostgreSQL y no hay llaves foráneas entre esquemas. Las reglas están en las entidades: una elección no se puede
> construir con fechas desordenadas y una mesa no admite más ocupados que su capacidad.»

**Dónde está**

- Módulos: carpetas `gestion`, `electorado`, `voting` y `results` en [`TSE/GT`](../src/main/java/TSE/GT)
- Ejemplos de invariantes: [`Election`](../src/main/java/TSE/GT/gestion/domain/Election.java), [`TableSlot`](../src/main/java/TSE/GT/electorado/domain/TableSlot.java)
- Datos por módulo: [`db/migration`](../src/main/resources/db/migration)

### 5. Comunicación por API pública, sin ciclos ni repositorios ajenos (7 pts)

**Qué decir**

> «Un módulo solo puede usar la carpeta `core/moduleapi` de otro, nunca su repositorio. ArchUnit lo comprueba en cada
> compilación. Cuando electorado necesitó datos de la elección se formaba un ciclo, y lo resolví invirtiendo la
> dependencia: electorado define la interfaz y gestion la implementa.»

**Dónde está**

- API pública de ejemplo: [`ElectionQueryApi`](../src/main/java/TSE/GT/gestion/core/moduleapi/ElectionQueryApi.java)
- Interfaces que evitan ciclos: [`ElectionRegistrationPort`](../src/main/java/TSE/GT/electorado/core/moduleapi/ElectionRegistrationPort.java), [`TallyPort`](../src/main/java/TSE/GT/gestion/core/port/out/TallyPort.java)
- Dependencias permitidas: [`ModuleBoundaryTest.java:24`](../src/test/java/TSE/GT/architecture/ModuleBoundaryTest.java#L24)
- Prueba de que no hay ciclos: [`ModuleBoundaryTest.java:179`](../src/test/java/TSE/GT/architecture/ModuleBoundaryTest.java#L179)

**Cómo demostrarlo:** Ejecuta `./mvnw test -Dtest=ModuleBoundaryTest`.

## CA, VSA, REPR y API (20)

### 6. CA/HA: dependencias hacia adentro y servicios externos tras interfaces (8 pts)

**Qué decir**

> «Las dependencias apuntan hacia el dominio, que es Java puro, sin Spring ni JPA, y una prueba lo comprueba. Los
> casos de uso solo conocen interfaces. Si cambio MinIO por otro servicio, escribo otro adaptador y el negocio no se
> toca.»

**Dónde está**

- RENAP: interfaz [`CitizenRegistry`](../src/main/java/TSE/GT/electorado/core/moduleapi/CitizenRegistry.java), adaptador [`RenapCitizenRegistryAdapter`](../src/main/java/TSE/GT/electorado/infrastructure/renap/RenapCitizenRegistryAdapter.java)
- Correo: interfaz [`MailSender`](../src/main/java/TSE/GT/platform/notifications/domain/MailSender.java), adaptador [`JavaMailSenderAdapter`](../src/main/java/TSE/GT/platform/notifications/infrastructure/mail/JavaMailSenderAdapter.java)
- Archivos: interfaz [`FileStoragePort`](../src/main/java/TSE/GT/platform/files/api/FileStoragePort.java), adaptador [`MinioFileStorageAdapter`](../src/main/java/TSE/GT/platform/files/infrastructure/storage/MinioFileStorageAdapter.java)
- Prueba del dominio puro: [`ModuleBoundaryTest.java:81`](../src/test/java/TSE/GT/architecture/ModuleBoundaryTest.java#L81)

### 7. VSA: código organizado por caso de uso (5 pts)

**Qué decir**

> «Cada caso de uso tiene su carpeta: `http` con el endpoint y `core` con el comando y el handler. Para cambiar el
> empadronamiento abro una sola carpeta, no cinco capas.»

**Dónde está**

- Ejemplo: [`TSE/GT/electorado/usecases/registration/registervoter`](../src/main/java/TSE/GT/electorado/usecases/registration/registervoter)
- Mapa de casos de uso: [`docs/proyecto1-docs/07b-mapa-slices-vsa-clean.md`](proyecto1-docs/07b-mapa-slices-vsa-clean.md)

### 8. REPR: un endpoint por operación, con su solicitud y respuesta (4 pts)

**Qué decir**

> «El endpoint convierte la solicitud HTTP en un comando, llama al handler y arma la respuesta. No tiene reglas de
> negocio ni devuelve objetos del dominio, y una prueba lo verifica.»

**Dónde está**

- Ejemplo completo: [`CastVoteRequest`](../src/main/java/TSE/GT/voting/usecases/castvote/http/CastVoteRequest.java), [`CastVoteEndpoint`](../src/main/java/TSE/GT/voting/usecases/castvote/http/CastVoteEndpoint.java), [`CastVoteResponse`](../src/main/java/TSE/GT/voting/usecases/castvote/http/CastVoteResponse.java)
- Prueba: [`ModuleBoundaryTest.java:332`](../src/test/java/TSE/GT/architecture/ModuleBoundaryTest.java#L332)

### 9. Bean Validation y errores en Problem Details (2 pts)

**Qué decir**

> «Bean Validation revisa el formato de la entrada y el dominio revisa las reglas. Un manejador global convierte los
> errores a Problem Details, con un `traceId` para buscarlos en los logs.»

**Dónde está**

- Validaciones de entrada: [`RegisterAccountRequest`](../src/main/java/TSE/GT/electorado/usecases/identity/registeraccount/http/RegisterAccountRequest.java)
- Manejador de errores: [`ApiExceptionHandler`](../src/main/java/TSE/GT/platform/shared/config/ApiExceptionHandler.java)

**Cómo demostrarlo:** Paso 4a: un CUI con formato inválido responde 400 con los campos incorrectos.

### 10. OpenAPI y Swagger UI (1 pt)

**Qué decir**

> «La API está documentada con OpenAPI y se puede probar desde Swagger con un token.»

**Dónde está**

- Contrato: [`docs/openapi.yaml`](openapi.yaml)

**Cómo demostrarlo:** Abre Swagger, pulsa **Authorize** y pega el token que devuelve `POST /auth/login`.

## Persistencia (8)

### 11. Diagrama de tablas y migraciones de Flyway (4 pts)

**Qué decir**

> «Flyway crea las tablas de cada esquema con su propio historial de versiones. Hibernate solo comprueba que
> coincidan; nunca modifica la base.»

**Dónde está**

- Diagrama: [`docs/diagrama-tablas.md`](diagrama-tablas.md)
- Migraciones: [`db/migration`](../src/main/resources/db/migration)
- Configuración por esquema: [`ModuleFlywayConfiguration`](../src/main/java/TSE/GT/configuration/ModuleFlywayConfiguration.java)

### 12. Restricciones, transacciones y consultas parametrizadas (4 pts)

**Qué decir**

> «Las reglas críticas también están en la base. Por ejemplo, un índice único impide dos partidos activos con el mismo
> nombre, sin importar mayúsculas o espacios. Los casos de uso que escriben son transaccionales y las consultas usan
> parámetros, así que no se concatena SQL.»

**Dónde está**

- Índice único de partidos: [`db/migration/parties/V1__create_parties.sql`](../src/main/resources/db/migration/parties/V1__create_parties.sql)
- Restricciones del voto: [`db/migration/voting/V1__create_voting.sql`](../src/main/resources/db/migration/voting/V1__create_voting.sql)
- Transacción: [`RegisterVoterHandler.java:41`](../src/main/java/TSE/GT/electorado/usecases/registration/registervoter/core/RegisterVoterHandler.java#L41)
- Consulta parametrizada: [`TableSlotJpaRepository`](../src/main/java/TSE/GT/electorado/infrastructure/persistence/registration/TableSlotJpaRepository.java)

## Seguridad (8)

### 13. JWT, autorización por rol y por recurso, 401 y 403 (6 pts)

**Qué decir**

> «El login devuelve un JWT que se envía como Bearer. Por rol uso `@PreAuthorize`. Por recurso, el handler compara al
> dueño: un representante solo ve su partido. El CUI sale del token, nunca del cuerpo, así nadie actúa por otra
> persona. Sin token es 401; sin permiso, 403.»

**Dónde está**

- Configuración y filtro: [`SecurityConfiguration`](../src/main/java/TSE/GT/platform/shared/config/SecurityConfiguration.java), [`JwtAuthenticationFilter`](../src/main/java/TSE/GT/platform/shared/config/JwtAuthenticationFilter.java)
- Permiso por rol: [`CreateElectionEndpoint`](../src/main/java/TSE/GT/gestion/usecases/elections/createelection/http/CreateElectionEndpoint.java)
- Permiso por recurso: [`GetPartyHandler`](../src/main/java/TSE/GT/gestion/usecases/parties/getparty/core/GetPartyHandler.java)

**Cómo demostrarlo:** Paso 5: crear una elección sin token da 401. Paso 5b: hacerlo como ciudadano da 403.

### 14. Contraseñas con hash y secretos fuera de Git (2 pts)

**Qué decir**

> «Las contraseñas se guardan con BCrypt. Las credenciales están en `.env`, que Git ignora; solo se sube el ejemplo sin
> valores reales.»

**Dónde está**

- Hash: [`BCryptPasswordHasher`](../src/main/java/TSE/GT/electorado/infrastructure/security/BCryptPasswordHasher.java)
- Secretos: [`.gitignore`](../.gitignore) y [`.env.example`](../.env.example)

## Funcionalidad: preparación electoral (11)

### 15. Autorregistro validado con RENAP e inicio de sesión (2 pts)

**Qué decir**

> «Al registrarse reviso que no exista la cuenta, consulto RENAP y exijo que la persona esté habilitada. Después
> guardo la contraseña con hash.»

**Dónde está**

- [`RegisterAccountHandler`](../src/main/java/TSE/GT/electorado/usecases/identity/registeraccount/core/RegisterAccountHandler.java), [`LoginHandler`](../src/main/java/TSE/GT/electorado/usecases/identity/login/core/LoginHandler.java)

**Cómo demostrarlo:** Pasos 4 (registro) y 4b (inicio de sesión).

### 16. Calendario y transiciones de estado (2 pts)

**Qué decir**

> «La elección pasa por CONFIGURACION, PROGRAMADA, ABIERTA, CERRADA y PUBLICADA, sin saltos. Cada cambio revisa el
> estado y la fecha. Para programarla también exijo una candidatura presidencial aprobada, centros con mesas y un
> candidato a alcalde por municipio.»

**Dónde está**

- Reglas de estado: [`Election`](../src/main/java/TSE/GT/gestion/domain/Election.java)
- Condiciones para programar: [`ScheduleElectionHandler`](../src/main/java/TSE/GT/gestion/usecases/elections/scheduleelection/core/ScheduleElectionHandler.java)

**Cómo demostrarlo:** Paso 14: programar antes de tiempo da 409. Paso 14b: ya se puede.

### 17. Gestión de centros y mesas (1 pt)

**Qué decir**

> «Solo el administrador los modifica y solo en CONFIGURACION. El municipio se valida contra el catálogo de RENAP.»

**Dónde está**

- Centros: [`TSE/GT/gestion/usecases/venues/managecenters`](../src/main/java/TSE/GT/gestion/usecases/venues/managecenters)
- Mesas: [`TSE/GT/gestion/usecases/venues/managetables`](../src/main/java/TSE/GT/gestion/usecases/venues/managetables)

**Cómo demostrarlo:** Pasos 7 a 8h. Paso 14c: después de programar, modificarlos da 409.

### 18. Inscripción de partidos (2 pts)

**Qué decir**

> «Valido el estado de la elección, el plazo, los datos y que nombre y siglas no se repitan. El logo y el documento
> deben ser del tipo correcto y haberlos subido el mismo representante.»

**Dónde está**

- [`RegisterPartyHandler`](../src/main/java/TSE/GT/gestion/usecases/parties/registerparty/core/RegisterPartyHandler.java), [`Party`](../src/main/java/TSE/GT/gestion/domain/Party.java)

**Cómo demostrarlo:** Pasos 9 (archivos) y 10 (partido). Paso 10a: un teléfono inválido da 400.

### 19. Inscripción de candidaturas (2 pts)

**Qué decir**

> «El partido debe estar aprobado y solo su representante puede inscribir. El candidato debe estar habilitado en
> RENAP, tener 18 años el día de la elección, no ser el representante y no tener otra candidatura activa.»

**Dónde está**

- [`CandidacyRequirements`](../src/main/java/TSE/GT/gestion/usecases/candidacies/registercandidacy/core/CandidacyRequirements.java), [`CandidateEligibilityPolicy`](../src/main/java/TSE/GT/gestion/domain/CandidateEligibilityPolicy.java)

**Cómo demostrarlo:** Pasos 11 (presidencia) y 12 (alcaldía). Paso 11a: el representante como candidato da 400.

### 20. Revisión: aprobar, observar, rechazar, corregir e historial (2 pts)

**Qué decir**

> «Solo se revisa lo que está PENDIENTE. Observar y rechazar exigen motivo. Si se observa, el representante corrige y
> vuelve a PENDIENTE. Cada revisión guarda el estado anterior, el nuevo, el motivo, la fecha y quién la hizo.»

**Dónde está**

- Revisar: [`ReviewPartyHandler`](../src/main/java/TSE/GT/gestion/usecases/parties/reviewparty/core/ReviewPartyHandler.java), [`ReviewCandidacyHandler`](../src/main/java/TSE/GT/gestion/usecases/candidacies/reviewcandidacy/core/ReviewCandidacyHandler.java)
- Corregir: [`ResubmitPartyHandler`](../src/main/java/TSE/GT/gestion/usecases/parties/resubmitparty/core/ResubmitPartyHandler.java), [`ResubmitCandidacyHandler`](../src/main/java/TSE/GT/gestion/usecases/candidacies/resubmitcandidacy/core/ResubmitCandidacyHandler.java)

**Cómo demostrarlo:** Pasos 10b (observar), 10b2 (aprobar sin corregir da 409), 10c (historial), 10d (corregir) y 10g (aprobar).

## Funcionalidad: empadronamiento, jornada y resultados (10)

### 21. Empadronamiento: elegibilidad y mesa con capacidad (3 pts)

**Qué decir**

> «Valido el plazo y la elegibilidad con RENAP. Asigno la primera mesa con cupo en su municipio de residencia. Si dos
> personas piden el último lugar, la base bloquea la mesa: la segunda espera y ve el cupo actualizado.»

**Dónde está**

- Caso de uso: [`RegisterVoterHandler.java:41`](../src/main/java/TSE/GT/electorado/usecases/registration/registervoter/core/RegisterVoterHandler.java#L41)
- Bloqueo de la mesa: [`TableSlotJpaRepository.java:15`](../src/main/java/TSE/GT/electorado/infrastructure/persistence/registration/TableSlotJpaRepository.java#L15)
- Criterio de asignación: [`docs/proyecto1-docs/adr/ADR-004-criterio-de-asignacion-de-mesa.md`](proyecto1-docs/adr/ADR-004-criterio-de-asignacion-de-mesa.md)

**Cómo demostrarlo:** Paso 15a. Paso 15b: empadronarse dos veces da 409.

### 22. Voto: papeleta, voto único y privacidad (3 pts)

**Qué decir**

> «El ciudadano elige una opción por cargo o vota en blanco. El voto único lo garantiza la llave primaria de elección y
> CUI: un segundo voto da 409 y no guarda nada. Una tabla guarda quién votó y otra qué se votó. La papeleta no lleva
> CUI, fecha ni mesa.»

**Dónde está**

- Caso de uso: [`CastVoteHandler.java:32`](../src/main/java/TSE/GT/voting/usecases/castvote/core/CastVoteHandler.java#L32)
- Tablas separadas: [`db/migration/voting/V1__create_voting.sql`](../src/main/resources/db/migration/voting/V1__create_voting.sql)

**Cómo demostrarlo:** Pasos 16b (papeleta), 16d (votar) y 16e (votar dos veces da 409).

### 23. Resultados: escrutinio, publicación y PDF (2 pts)

**Qué decir**

> «Los votos se cuentan en la misma transacción del cierre: si el conteo falla, la elección no se cierra. Primero se
> publican los preliminares y después los definitivos, que se consultan en JSON o en PDF.»

**Dónde está**

- Escrutinio: [`TallyHandler.java:45`](../src/main/java/TSE/GT/results/usecases/tally/core/TallyHandler.java#L45)
- Publicación: [`PublishResultsHandler`](../src/main/java/TSE/GT/results/usecases/publishresults/core/PublishResultsHandler.java)
- PDF: [`ResultsPdfRenderer`](../src/main/java/TSE/GT/results/usecases/getresults/http/ResultsPdfRenderer.java)

**Cómo demostrarlo:** Pasos 17a (cierre), 17c y 17e (publicación) y 18a (PDF). Paso 17b: publicar los definitivos primero da 409.

### 24. Consultas: participación pública y reportes (2 pts)

**Qué decir**

> «La participación es pública desde que abre la elección y se puede filtrar por territorio. El reporte de ocupación de
> mesas es solo para el administrador.»

**Dónde está**

- [`ParticipationHandler`](../src/main/java/TSE/GT/results/usecases/participation/core/ParticipationHandler.java), [`OccupancyReportHandler`](../src/main/java/TSE/GT/gestion/usecases/venues/occupancyreport/core/OccupancyReportHandler.java)

**Cómo demostrarlo:** Pasos 16f (participación) y 15d (ocupación). Paso 15e: la ocupación como ciudadano da 403.

## Funcionalidad: integraciones externas (4)

### 25. RENAP: consumo y manejo de fallos (2 pts)

**Qué decir**

> «Pido un token OAuth2 y lo reutilizo. Hay un límite de 3 segundos para conectar y 10 para leer. Si RENAP falla,
> respondo un error claro y no se guarda nada.»

**Dónde está**

- Consulta: [`RenapCitizenRegistryAdapter.java:48`](../src/main/java/TSE/GT/electorado/infrastructure/renap/RenapCitizenRegistryAdapter.java#L48)
- Token: [`RenapCitizenRegistryAdapter.java:131`](../src/main/java/TSE/GT/electorado/infrastructure/renap/RenapCitizenRegistryAdapter.java#L131)

**Cómo demostrarlo:** Ejecuta [`requests/renap.http`](../requests/renap.http). El CUI `9999999990001` da 503; `9999999990002` da 502; `9999999990003` da 502 tras
10 segundos.

### 26. Correo: envío verificable y registro de notificaciones (1 pt)

**Qué decir**

> «Cada notificación guarda destinatario, trámite, estado, intentos y fecha. Si el correo falla queda como FALLIDA,
> pero el trámite no se pierde.»

**Dónde está**

- [`SendNotificationHandler`](../src/main/java/TSE/GT/platform/notifications/features/sendnotification/SendNotificationHandler.java), [`JavaMailSenderAdapter`](../src/main/java/TSE/GT/platform/notifications/infrastructure/mail/JavaMailSenderAdapter.java)

**Cómo demostrarlo:** Abre Mailpit después del paso 10g y ejecuta el paso 19a.

### 27. Archivos: carga y descarga en un servicio externo (1 pt)

**Qué decir**

> «El archivo va a MinIO y en la base solo quedan sus datos. El logo es público cuando el partido está aprobado; los
> documentos solo los ven quien los subió, los revisores y el administrador.»

**Dónde está**

- Carga: [`UploadFileEndpoint`](../src/main/java/TSE/GT/platform/files/features/uploadfile/UploadFileEndpoint.java)
- Descarga: [`DownloadFileEndpoint`](../src/main/java/TSE/GT/composition/DownloadFileEndpoint.java)
- Tipo, tamaño y contenido: [`DefaultFilePolicy`](../src/main/java/TSE/GT/platform/files/infrastructure/DefaultFilePolicy.java)

**Cómo demostrarlo:** Pasos 9 (carga), 20 (documento privado) y 20a (logo público). Los archivos se ven en MinIO.

## Testing (10)

### 28. Pruebas unitarias con cobertura mínima del 50 % (4 pts)

**Qué decir**

> «Son 122 pruebas y todas pasan. La lógica de negocio tiene 92 % de cobertura y el proyecto completo, 64 %. Si la
> lógica de negocio baja del 50 %, la compilación falla.»

**Dónde está**

- Reporte: [`docs/jacoco/index.html`](jacoco/index.html) (ábrelo en el navegador)
- Mínimo configurado: [`pom.xml`](../pom.xml)
- Ejemplos: [`DomainModelTest`](../src/test/java/TSE/GT/domain/DomainModelTest.java), [`CastVoteHandlerTest`](../src/test/java/TSE/GT/voting/CastVoteHandlerTest.java)

**Cómo demostrarlo:** `./mvnw verify`

### 29. Pruebas de API con MockMvc (2 pts)

**Qué decir**

> «Comprueban los códigos 401, 403, 400, 404, 405 y 415 y el formato de los errores.»

**Dónde está**

- [`ApiSecurityAndValidationTest`](../src/test/java/TSE/GT/api/ApiSecurityAndValidationTest.java), [`CastVoteEndpointTest`](../src/test/java/TSE/GT/voting/CastVoteEndpointTest.java)

**Cómo demostrarlo:** `./mvnw test -Dtest=ApiSecurityAndValidationTest`

### 30. Tres pruebas de integración con Testcontainers (4 pts)

**Qué decir**

> «Usan un PostgreSQL real en un contenedor. La primera manda 12 solicitudes para 3 cupos y entran exactamente 3. La
> segunda manda 8 votos simultáneos del mismo ciudadano y se acepta 1. La tercera comprueba que la base rechaza un
> partido repetido.»

**Dónde está**

- Capacidad de mesa: [`ElectoralConstraintsIntegrationTest.java:66`](../src/test/java/TSE/GT/integration/ElectoralConstraintsIntegrationTest.java#L66)
- Papeleta única: [`ElectoralConstraintsIntegrationTest.java:114`](../src/test/java/TSE/GT/integration/ElectoralConstraintsIntegrationTest.java#L114)
- Unicidad de partido: [`ElectoralConstraintsIntegrationTest.java:164`](../src/test/java/TSE/GT/integration/ElectoralConstraintsIntegrationTest.java#L164)

**Cómo demostrarlo:** `./mvnw test -Dtest=ElectoralConstraintsIntegrationTest`

## Operación y entrega (6)

### 31. Dockerfile, Docker Compose, Docker Hub y logs (6 pts)

**Qué decir**

> «El Dockerfile compila en una etapa y ejecuta en otra más liviana, con un usuario sin privilegios. Compose levanta la
> API, PostgreSQL, Mailpit y MinIO. La imagen está publicada con versión en Docker Hub.»

**Dónde está**

- [`Dockerfile`](../Dockerfile), [`compose.yaml`](../compose.yaml)
- Imagen: https://hub.docker.com/r/gerardotax/tse-backend

**Cómo demostrarlo:** `docker compose -p tse-prueba -f compose.yaml -f compose.prueba.yaml logs -f app`

**Pendiente:** la imagen publicada es la `1.0.0`, que no tiene las últimas correcciones. Falta publicar la `1.0.1`.

## Preguntas probables

- **¿Por qué no microservicios?** El voto y el padrón necesitan transacciones locales; separarlos agregaría
  consistencia distribuida sin beneficio a esta escala.
- **¿Por qué bloqueo pesimista en las mesas?** Muchos compiten por la misma fila. Con uno optimista habría muchos
  reintentos; aquí cada solicitud espera su turno.
- **¿Por qué el voto no usa un bloqueo?** La llave primaria basta: el segundo `INSERT` falla y revierte todo.
- **¿Qué pasa si RENAP se cae al empadronar?** Se responde un error 502 o 503 y no se guarda ni cupo ni padrón.
- **¿Consultas RENAP dentro de una transacción?** Sí. Mantiene ocupada una conexión mientras espera, hasta 10 segundos.
  Una mejora sería consultar antes de abrirla.
- **¿El correo se envía antes de confirmar la transacción?** Sí. Si el commit fallara, el correo ya habría salido. La
  mejora sería enviarlo después del commit.
