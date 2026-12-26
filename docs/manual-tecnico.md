# Manual técnico: sistema electoral distribuido

Describe la arquitectura del Proyecto 2 para quien la evalúe, la opere o la modifique. Las razones están en los [ADR](adr/); el avance, en el [plan de migración](plan-migracion.md).

**Alcance verificado.** El 26 de diciembre de 2026 se ejecutaron las pruebas de los seis módulos y la colección completa contra el sistema en Compose. Los resultados están en [Evidencias](#evidencias).

## Contenido

1. [Arquitectura](#arquitectura)
2. [Propiedad de los datos](#propiedad-de-los-datos)
3. [SAGA de empadronamiento](#saga-de-empadronamiento)
4. [Ventana de consistencia eventual](#ventana-de-consistencia-eventual)
5. [Eventos](#eventos)
6. [Privacidad del voto](#privacidad-del-voto)
7. [Seguridad](#seguridad)
8. [Resiliencia](#resiliencia)
9. [Trazas, logs y salud](#trazas-logs-y-salud)
10. [Contratos HTTP](#contratos-http)
11. [Cómo demostrar cada caso](#cómo-demostrar-cada-caso)
12. [Evidencias](#evidencias)

## Arquitectura

### C4: contexto

```mermaid
flowchart TB
    ciudadano["Ciudadano<br/>[Persona]<br/>Se registra, se empadrona y vota"]
    revisor["Revisor<br/>[Persona]<br/>Revisa partidos y candidaturas"]
    admin["Administrador<br/>[Persona]<br/>Gestiona la elección y publica resultados"]
    sistema["Sistema electoral<br/>[Sistema]"]
    renap["RENAP<br/>[Sistema externo]<br/>Identidad y territorio"]
    correo["Proveedor de correo<br/>[Sistema externo]<br/>SMTP"]

    ciudadano -->|HTTPS/JSON| sistema
    revisor -->|HTTPS/JSON| sistema
    admin -->|HTTPS/JSON| sistema
    sistema -->|"Consulta ciudadanos y territorio (HTTPS)"| renap
    sistema -->|"Envía avisos (SMTP)"| correo
```

### C4: contenedores

```mermaid
flowchart TB
    cliente["Clientes"]
    subgraph sistema["Sistema electoral"]
        gateway["Gateway<br/>[Spring Cloud Gateway]<br/>:8080"]
        eureka["Eureka<br/>[Registro de servicios]<br/>:8761"]
        mono["monolito-electoral<br/>[Spring Boot]"]
        emp["empadronamiento-service<br/>[Spring Boot]"]
        vot["votacion-service<br/>[Spring Boot]"]
        noti["notificaciones-service<br/>[Spring Boot]"]
        mq[["RabbitMQ<br/>tse.eventos"]]
        dbm[("BD monolito")]
        dbe[("BD empadronamiento")]
        dbv[("BD votacion")]
        dbn[("BD notificaciones")]
        s3[("MinIO<br/>archivos")]
    end
    renap["RENAP"]
    smtp["Correo SMTP"]

    cliente -->|HTTP + JWT| gateway
    gateway -->|lb://| mono
    gateway -->|lb://| emp
    gateway -->|lb://| vot
    gateway -->|lb://| noti
    emp -->|"Ciudadano y lugares<br/>HTTP + JWT de servicio"| mono
    vot -->|"Respaldo del padrón<br/>HTTP + JWT de servicio"| emp
    mono <-->|eventos| mq
    emp <-->|eventos| mq
    vot <-->|eventos| mq
    mq -->|eventos| noti
    mono --> dbm
    mono --> s3
    emp --> dbe
    vot --> dbv
    noti --> dbn
    mono -->|HTTPS| renap
    noti -->|SMTP| smtp
```

El Gateway y los cuatro servicios se registran en Eureka y resuelven allí los nombres lógicos. Se omiten esas flechas para no recargar el diagrama.

| Aplicación | Puerto propio | Carpeta |
|---|---|---|
| `monolito-electoral` | 8080 | `GT/` |
| `empadronamiento-service` | 8082 | `empadronamiento-service/` |
| `votacion-service` | 8083 | `votacion-service/` |
| `notificaciones-service` | 8084 | `notificaciones-service/` |
| `gateway` | 8080 | `gateway/` |
| `eureka-server` | 8761 | `eureka-server/` |

En Compose, el puerto 8080 del equipo es del Gateway y el monolito se publica en `127.0.0.1:8081` para las pruebas de acceso directo. Los puertos 8081 a 8084 solo escuchan en `127.0.0.1`. Todas las API usan el prefijo `/api/v1`.

### Estructura interna

Cada servicio separa `domain` (agregados y reglas), `usecases/<caso>/core` y `/http` (un corte vertical por caso, con su endpoint), `core` (puertos, eventos y API de módulo), `infrastructure` (adaptadores) y `platform` (código técnico común, copiado; ver [ADR-01](adr/01-extraccion-de-servicios.md)). Los límites se comprueban con ArchUnit en `ModuleBoundaryTest` (monolito) y `CleanArchitectureTest` (empadronamiento).

Agregados que protegen invariantes:

- `TableOccupancy`: la ocupación nunca sale de `[0, capacidad]`.
- `SeatReservation`: una reserva liberada no vuelve a usarse, y su identificador no sirve para otra solicitud.
- `RegistrationSaga`: solo admite las transiciones válidas.
- `BallotPaper`: la papeleta exige una selección válida por cargo.
- `ReplicatedElection`: la copia de la elección no salta estados y tolera eventos repetidos.
- `ElectionResult`: los definitivos solo se publican después de los preliminares.
- `Notification`: decide cuándo reintentar y cuándo queda `FALLIDA`.

## Propiedad de los datos

Cada servicio tiene una base PostgreSQL con credenciales y migraciones propias. Ninguno lee tablas de otro.

| Servicio | Esquemas | Datos propios | Copias de otros |
|---|---|---|---|
| Monolito | `identity`, `renap`, `elections`, `venues`, `parties`, `candidacies`, `files`, `messaging` | Cuentas, catálogo territorial, elecciones, centros, mesas, **ocupación y reservas**, partidos, candidaturas y archivos | Catálogo territorial de RENAP |
| Empadronamiento | `registration`, `messaging` | **Padrón** y ejecuciones de la SAGA | Fechas y nombre de la elección |
| Votación | `voting`, `results`, `replica`, `messaging` | Participación, papeletas, selecciones y resultados | Estado de la elección, papeleta y padrón |
| Notificaciones | `notifications`, `messaging` | Notificaciones, estados e intentos | Ninguna |

`messaging` existe en cada base con dos tablas propias: `outbox_event` (por publicar) y `processed_event` (ya aplicados).

La vigencia y los riesgos de cada copia están en [ADR-05](adr/05-padron-y-estrategia-de-datos.md).

## SAGA de empadronamiento

Empadronamiento la orquesta. `POST /api/v1/elections/{id}/registration` toma el CUI del token, nunca del cuerpo de la petición.

### Camino exitoso

```mermaid
sequenceDiagram
    actor C as Ciudadano
    participant E as Empadronamiento
    participant M as Monolito
    participant R as RENAP
    participant Q as RabbitMQ

    C->>E: POST /elections/{id}/registration
    E->>E: 1. Validar elección, plazo y padrón<br/>Guardar SAGA INICIADA
    E->>M: 2. GET /internal/citizens/{cui}
    M->>R: Consultar ciudadano
    R-->>M: Datos
    M-->>E: Nacimiento, habilitación, municipio, correo
    E->>E: Validar edad y habilitación<br/>Guardar RESERVANDO
    E->>M: 3. PUT /internal/seat-reservations/{sagaId}
    M->>M: Bloquear mesa y ocupar un lugar
    M-->>E: 200, centro y mesa
    E->>E: Guardar LUGAR_RESERVADO
    E->>E: 4 y 5. Una transacción:<br/>padrón + COMPLETADA + evento
    E-->>C: 201, centro y mesa
    E->>Q: EmpadronamientoConfirmado
```

### Camino compensado

```mermaid
sequenceDiagram
    actor C as Ciudadano
    participant E as Empadronamiento
    participant M as Monolito

    C->>E: POST /elections/{id}/registration
    E->>M: 2. GET /internal/citizens/{cui}
    M-->>E: Datos del ciudadano
    E->>M: 3. PUT /internal/seat-reservations/{sagaId}
    alt Falla el registro en el padrón
        M-->>E: 200, lugar reservado
        E->>E: 4. Falla y se revierte la transacción
    else Resultado incierto
        M--xE: Tiempo agotado, 5xx o conexión perdida
    end
    E->>E: Guardar COMPENSANDO y el motivo
    E->>M: DELETE /internal/seat-reservations/{sagaId}
    M->>M: Liberar, o anotar LIBERADA<br/>si la reserva no llegó
    M-->>E: 204
    E->>E: Guardar COMPENSADA
    E-->>C: 503 o 504 con sagaId, sagaState y failureCode
```

### Estados

```mermaid
stateDiagram-v2
    [*] --> INICIADA: solicitud válida
    INICIADA --> RESERVANDO: ciudadano elegible
    INICIADA --> FALLIDA: no elegible o sin respuesta
    RESERVANDO --> LUGAR_RESERVADO: lugar asignado
    RESERVANDO --> FALLIDA: rechazo del monolito
    RESERVANDO --> COMPENSANDO: resultado incierto
    LUGAR_RESERVADO --> COMPLETADA: padrón y evento confirmados
    LUGAR_RESERVADO --> COMPENSANDO: falla el padrón
    COMPENSANDO --> COMPENSADA: lugar liberado
    COMPENSANDO --> COMPENSANDO: liberación pendiente
    COMPLETADA --> [*]
    COMPENSADA --> [*]
    FALLIDA --> [*]
```

`FALLIDA` significa que terminó sin nada que liberar; `COMPENSADA`, que hubo o pudo haber un lugar y se liberó.

Una solicitud rechazada en el paso 1 (elección desconocida, plazo vencido o ciudadano ya empadronado) responde 404 o 409 y no crea una ejecución.

| `failureCode` | Respuesta | Causa |
|---|---|---|
| `NO_ELEGIBLE` | 400 | No está en RENAP, está inhabilitado o es menor de edad |
| `SIN_CUPO` | 409 | El monolito rechazó la reserva |
| `CONFLICTO` | 409 | Ya existía en el padrón al escribirlo |
| `TIEMPO_AGOTADO` | 504 | El monolito o RENAP no respondió a tiempo |
| `SERVICIO_NO_DISPONIBLE` | 503 | Servicio caído, circuito abierto o bulkhead lleno |
| `REGISTRO_FALLIDO` | 503 | Falló la escritura del padrón |
| `INTERRUMPIDA` | 503 | La cerró el proceso de recuperación |

### Consulta

- `GET /api/v1/registration-sagas/{id}`: una ejecución con sus pasos. Un ciudadano que pide una ajena recibe 404.
- `GET /api/v1/registration-sagas?electionId=&cui=&state=&page=&size=`: el administrador ve todas; el ciudadano, solo las suyas, aunque envíe otro CUI.
- `GET /api/v1/elections/{id}/registration/me`: el empadronamiento del ciudadano.

### Recuperación

Cada 5 s se buscan ejecuciones no terminadas y sin cambios durante más de 30 s (`saga.recovery.stalled-after`):

| Estado | Acción |
|---|---|
| `INICIADA` | Pasa a `FALLIDA`: aún no se había pedido un lugar |
| `RESERVANDO`, `LUGAR_RESERVADO` | Se compensa |
| `COMPENSANDO` | Se reintenta la liberación, sin límite de intentos |

Cada reintento actualiza la fecha de la ejecución, así que una liberación pendiente se repite aproximadamente cada 30 o 35 s. Si la ejecución original seguía viva, la versión optimista deja avanzar solo a una; la otra revierte su transacción.

### Capacidad e idempotencia en el monolito

- Un bloqueo consultivo por identificador serializa las peticiones de una misma reserva.
- La fila de la mesa se bloquea antes de cambiar la ocupación. Una restricción `CHECK` es la última defensa.
- Repetir el `PUT` devuelve el mismo lugar. Repetir el `DELETE` responde 204 sin liberar otro.
- Un `DELETE` de una reserva desconocida la guarda como `LIBERADA`. Si la reserva llega después, recibe 409.

## Ventana de consistencia eventual

Entre el paso 3 y el final de la SAGA hay un lugar **ocupado en el monolito sin empadronamiento confirmado**.

| Situación | Duración de la ventana |
|---|---|
| Ejecución normal | Lo que tarda la transacción del padrón |
| Falla el padrón y el monolito responde | Lo que tarda la liberación |
| Reserva incierta | Hasta 9,6 s de intentos de reserva, más la liberación |
| Empadronamiento cae tras reservar | Desde que vuelve a arrancar: hasta unos 35 s, contados desde el último cambio |
| El monolito no responde a la liberación | Hasta que vuelva, más unos 35 s como máximo |

Los 9,6 s son tres intentos de 1 s de conexión y 2 s de lectura, más esperas de 0,2 y 0,4 s.

**En el reporte de ocupación.** `GET /api/v1/elections/{id}/occupancy` se calcula solo con datos del monolito. Su campo `registered` cuenta **lugares ocupados**, incluidos los reservados por ejecuciones en curso o pendientes de liberar. Durante la ventana puede ser mayor que el padrón, y `available`, menor que el cupo real. Es intencional: un lugar reservado debe contar para no exceder la capacidad. El reporte converge cuando terminan las ejecuciones.

**Otras ventanas.** Un ciudadano recién empadronado puede no estar aún en la copia de votación; lo cubre el respaldo HTTP. Una elección recién programada tarda en admitir empadronamientos lo que tarde el evento; hasta entonces se responde 404.

### Comprobar la consistencia

Compare, para una misma elección, ambas bases:

```sql
-- Base del monolito
select sum(occupied) from venues.table_occupancy where election_id = :eleccion;

-- Base de empadronamiento
select count(*) from registration.voter_registration where election_id = :eleccion;
select state, count(*) from registration.saga where election_id = :eleccion group by state;
```

La ocupación debe ser igual al padrón cuando no quedan ejecuciones en `RESERVANDO`, `LUGAR_RESERVADO` o `COMPENSANDO`. Si no lo es, busque reservas sin inscripción: `venues.seat_reservation.id` es el mismo valor que `voter_registration.id`.

## Eventos

Todos usan el exchange `tse.eventos` (tipo topic) y este sobre:

| Campo | Contenido |
|---|---|
| `eventId` | UUID; clave de idempotencia |
| `type`, `version` | Nombre y versión del contrato |
| `occurredAt` | Fecha de ocurrencia, en UTC |
| `producer` | Servicio que lo publica |
| `data` | Datos de negocio |

La traza viaja en el encabezado `X-Trace-Id` del mensaje.

### Catálogo

| Evento (v1) | Clave | Productor | Consumidor → cola |
|---|---|---|---|
| `EleccionProgramada` | `eleccion.programada` | Monolito | Empadronamiento → `empadronamiento.elecciones`<br/>Votación → `votacion.elecciones` |
| `EleccionAbierta` | `eleccion.abierta` | Monolito | Votación → `votacion.elecciones` |
| `EleccionCerrada` | `eleccion.cerrada` | Monolito | Votación → `votacion.elecciones` |
| `RevisionResuelta` | `tramite.revision-resuelta` | Monolito | Notificaciones → `notificaciones.tramites` |
| `EmpadronamientoConfirmado` | `empadronamiento.confirmado` | Empadronamiento | Notificaciones → `notificaciones.tramites`<br/>Votación → `votacion.empadronamientos` |
| `ResultadosDefinitivosPublicados` | `resultados.definitivos-publicados` | Votación | Monolito → `monolito.resultados` |

Cada cola `<nombre>` tiene su cola de mensajes fallidos `<nombre>.dlq`, enlazada al exchange `tse.eventos.dlx`.

Los tres eventos de una elección comparten cola para conservar su orden. `votacion.elecciones` es además de consumidor único activo: con varias instancias, solo una la atiende.

### Campos y ejemplos

Los valores son ficticios.

**EleccionProgramada.** Entrega fechas, municipios con mesas y la papeleta congelada. `position` es `PRESIDENCIA` o `ALCALDIA`; `municipalityCode` es nulo para la presidencia.

```json
{
  "eventId": "0b8f6c1e-6f0e-4a53-9d0a-1f2e3d4c5b6a",
  "type": "EleccionProgramada",
  "version": 1,
  "occurredAt": "2027-10-01T15:00:00Z",
  "producer": "monolito-electoral",
  "data": {
    "electionId": "70000000-0000-0000-0000-000000000002",
    "code": "DEMO-2028",
    "name": "Elecciones Demo 2028",
    "registrationDeadline": "2027-12-31T23:59:59Z",
    "votingStart": "2028-01-16T12:00:00Z",
    "votingEnd": "2028-01-16T22:00:00Z",
    "municipalities": [{ "code": "0101", "departmentCode": "01" }],
    "ballot": [{
      "candidacyId": "3c1d2e4f-0000-4000-8000-000000000001",
      "position": "PRESIDENCIA",
      "municipalityCode": null,
      "candidateName": "Persona Ficticia",
      "partyName": "Partido Ficticio",
      "partyAcronym": "PF",
      "photoFileId": "3c1d2e4f-0000-4000-8000-000000000002"
    }]
  }
}
```

En los siguientes ejemplos se muestra solo `data`.

**EleccionAbierta** y **EleccionCerrada.** Habilitan la votación; la cierran y desencadenan el escrutinio.

```json
{ "electionId": "70000000-0000-0000-0000-000000000002", "openedAt": "2028-01-16T12:00:05Z" }
```

```json
{ "electionId": "70000000-0000-0000-0000-000000000002", "closedAt": "2028-01-16T22:00:03Z" }
```

**RevisionResuelta.** `process` es `PARTIDO` o `CANDIDATURA`; `recipient`, el correo del representante; `reason` puede ser nulo.

```json
{
  "process": "PARTIDO",
  "requestId": "5a000000-0000-4000-8000-000000000001",
  "electionId": "70000000-0000-0000-0000-000000000002",
  "requestName": "Partido Ficticio",
  "previousStatus": "PENDIENTE",
  "newStatus": "OBSERVADO",
  "reason": "Falta la firma del acta",
  "recipient": "representante@example.com"
}
```

**EmpadronamientoConfirmado.** Avisa al ciudadano y alimenta la copia del padrón. Lleva CUI y correo porque sus consumidores los necesitan; no contiene nada sobre el voto.

```json
{
  "registrationId": "9d000000-0000-4000-8000-000000000001",
  "electionId": "70000000-0000-0000-0000-000000000002",
  "electionName": "Elecciones Demo 2028",
  "citizenCui": "2000000000001",
  "email": "ciudadano@example.com",
  "tableId": "50000000-0000-0000-0000-000000000021",
  "tableCode": "T21",
  "centerId": "60000000-0000-0000-0000-000000000021",
  "centerCode": "C21",
  "departmentCode": "01",
  "municipalityCode": "0101",
  "registeredAt": "2027-11-05T16:20:00Z"
}
```

**ResultadosDefinitivosPublicados.** El monolito lleva la elección a `PUBLICADA`; solo lee `electionId`.

```json
{ "electionId": "70000000-0000-0000-0000-000000000002", "publishedAt": "2028-01-17T09:00:00Z" }
```

### Entrega, duplicados y reintentos

- **Publicación:** el evento se guarda en la transacción de negocio y se envía al confirmarse. Ver [ADR-06](adr/06-perdida-de-eventos.md).
- **Consumo:** un mensaje a la vez por cola e instancia. El efecto y el registro en `processed_event` van en una transacción.
- **Reintentos:** la primera entrega y hasta 4 reintentos, con esperas de 1, 2, 4 y 8 s (`EVENTS_RETRY_INITIAL_MS`, `EVENTS_MAX_RETRIES`). Después, el mensaje pasa a la DLQ.
- **Versiones:** un consumidor ignora los campos que no conoce, así que agregar campos no rompe el contrato. Un cambio incompatible requiere una versión y una clave nuevas; hoy ningún consumidor comprueba el campo `version`.

### Reprocesar un mensaje de la DLQ

1. Busque en los logs del consumidor el `traceId` del mensaje y corrija la causa.
2. En el panel de RabbitMQ, abra `<cola>.dlq` y use **Get messages**. Copie el cuerpo y el encabezado `X-Trace-Id`.
3. Publíquelo en el exchange por defecto con la clave `<cola>`, el mismo cuerpo y el encabezado. Así llega solo a ese consumidor.
4. Compruebe que se procesó y retire el original de la DLQ.

Es seguro repetirlo: el fallo revirtió el registro del evento, y si ya se hubiera aplicado se ignoraría. Si fallaron varios eventos de una elección, reprocese en orden: programada, abierta, cerrada.

### Eventos que no salen

```sql
select seq, type, attempts, last_error from messaging.outbox_event
where published_at is null order by seq;
```

El primero bloquea a los demás. `No queue is bound to ...` indica que ningún consumidor ha creado su cola: arranque el servicio que falta y el envío continuará solo.

## Privacidad del voto

**Regla:** ninguna tabla, evento, log, encabezado ni reporte puede relacionar a un ciudadano con sus selecciones.

La votación separa dos hechos que se confirman en una misma transacción:

| Tabla | Sabe | No sabe |
|---|---|---|
| `voting.participation` | Ciudadano, elección, mesa y **día** | Identificador de la papeleta, hora |
| `voting.ballot` | Identificador aleatorio, elección y municipio | Ciudadano, mesa, fecha |
| `voting.selection` | Papeleta, cargo y candidatura o voto en blanco | Ciudadano |

En `V2__voting.sql` no hay llave ni marca de tiempo que las una.

Durante esa transacción se bloquea la elección en modo compartido; el cierre pide el bloqueo exclusivo. Así, el escrutinio espera a los votos en curso y ninguno entra después. El cierre y el escrutinio se confirman juntos.

Qué riesgo cubre cada medida en el sistema distribuido:

| Vía de correlación | Medida | Estado |
|---|---|---|
| Eventos | Ninguno se publica al votar. El único evento de votación es `ResultadosDefinitivosPublicados`, sin conteos | Leído en el código |
| Padrón | Empadronamiento conoce ciudadano y mesa, no las papeletas | Leído en el código |
| Respuesta al votar | Acuse neutro (`VOTO_RECIBIDO`), sin identificador de papeleta | Leído en el código |
| Logs | No se registran el CUI junto con selecciones, ni cuerpos de peticiones de voto | Revisado: tras votar, los logs de votación y del Gateway no contienen ni CUI ni selecciones |
| Traza | El `traceId` no se guarda con la papeleta | Sin columna en la tabla |
| Datos del Proyecto 1 | El script copia participación y papeletas por separado, cada una en el orden de su clave | Leído en el código |
| Municipio con un solo voto | Los resultados son agregados, pero un total de 1 revela la selección | Riesgo aceptado |

**Límites.** Quien administre la base de votación podría intentar correlacionar filas por su orden físico, por el identificador interno de transacción (`xmin`, el mismo en la participación y la papeleta porque se confirman juntas) o por el registro de transacciones de PostgreSQL. Se reduce restringiendo ese acceso; no se elimina sin cifrado de papeletas, que está fuera del alcance.

**Otros datos personales.** Los eventos publicados se borran del outbox a los 7 días. Conservan datos personales sin plazo de borrado: las ejecuciones de la SAGA (CUI y correo) y los mensajes que queden en una DLQ.

## Seguridad

| | Usuario | Servicio |
|---|---|---|
| Emisor | Monolito, al iniciar sesión | El servicio que llama |
| Secreto | `JWT_SECRET` | `SERVICE_JWT_SECRET` |
| Roles | `ADMIN`, `REVIEWER`, `CITIZEN` | `SERVICE` |
| Vigencia | 3600 s (`JWT_EXPIRATION_SECONDS`) | 60 s; se rechazan las emitidas para más de 5 min |
| Identidad | `sub` | `iss` y `sub`: quien llama; `aud`: destino |
| Puede usar | Rutas de usuario | Solo `/internal/**` |

Resultado en cada servicio, sin importar si la petición pasó por el Gateway:

| Petición | Respuesta |
|---|---|
| Sin token, o con uno vencido o mal firmado | 401 |
| Rol de usuario sin permiso | 403 |
| Token de usuario en `/internal/**` | 403 |
| Token de servicio en una ruta de usuario | 403 |
| Token de servicio destinado a otro servicio | 401 |

Son públicas sin token las rutas de salud, OpenAPI y, en el monolito, `/auth/login`, `/auth/register`, `/public/**` y `GET /files/*`. OpenAPI solo se activa en el perfil `demo` o con `OPENAPI_ENABLED`.

**Gateway:** lista cerrada de rutas, en `gateway/`; `/internal/**` y `/actuator/**` responden 404. Valida el JWT de usuario y responde 400 a las rutas con `..`, `//`, `;` o `%`. En una ruta pública, un token inválido se descarta y la petición sigue como anónima.

Los secretos llegan por variables de entorno. `JWT_SECRET` y `SERVICE_JWT_SECRET` no tienen valor por defecto en los servicios extraídos ni en el perfil `prod` del monolito: sin ellos no arrancan. Más en [ADR-03](adr/03-comunicacion-y-seguridad.md).

## Resiliencia

Valores de `empadronamiento-service/src/main/resources/application.properties`; los razona [ADR-04](adr/04-resiliencia.md).

| Parámetro | Valor | Variable |
|---|---|---|
| Conexión | 1 s | `CLIENT_CONNECT_TIMEOUT` |
| Consulta de ciudadano | 4 s | `CLIENT_CITIZENS_TIMEOUT` |
| Reserva y liberación | 2 s | `CLIENT_SEATS_TIMEOUT` |
| Consulta del padrón, en votación | 2 s | `CLIENT_ROLL_TIMEOUT` |
| Intentos | 3, con esperas de 200 y 400 ms | `RESILIENCE_MAX_ATTEMPTS`, `RESILIENCE_RETRY_INITIAL_WAIT` |
| Apertura del circuito | 50 % de fallos en 10 llamadas, mínimo 5 | |
| Circuito abierto | 15 s; luego 2 llamadas de prueba | `RESILIENCE_OPEN_DURATION` |
| Bulkhead de RENAP | 10 simultáneas, sin espera | `CLIENT_CITIZENS_MAX_CONCURRENT` |
| Espera de la petición de empadronamiento | 8 s | `SAGA_MAX_WAIT` |
| Monolito hacia RENAP | 3 s de conexión; 10 s de lectura, 3.5 s en Compose | `HTTP_CONNECT_TIMEOUT_MS`, `HTTP_READ_TIMEOUT_MS` (`RENAP_READ_TIMEOUT_MS` en `.env`) |

El estado de los circuitos se consulta con `GET /api/v1/actuator/circuits` (rol `ADMIN`) directamente en el servicio.

**Descubrimiento.** Los servicios renuevan su registro cada 5 s y expiran a los 15 s; los clientes actualizan el registro cada 5 s y el balanceador guarda las instancias otros 5 s. Tras reiniciar un servicio, sus clientes pueden tardar unos segundos en volver a verlo.

**Notificaciones.** `notifications.max-attempts` es 5, con espera inicial de 2 s que se duplica: 2, 4, 8 y 16 s entre intentos. Agotados, queda `FALLIDA`. Cada segundo se toman los avisos cuyo turno llegó, y dos instancias nunca toman el mismo.

Un evento repetido no crea otro aviso, porque `event_id` es único. Queda un caso de correo doble: si el servicio cae después de enviar y antes de anotarlo, el aviso se repite al vencer su reserva de 60 s (`notifications.attempt-lease`). SMTP no permite evitarlo.

## Trazas, logs y salud

**Traza.** `X-Trace-Id` entra por HTTP o se genera, aparece como `traceId` en cada línea de log, viaja en las llamadas entre servicios y en los mensajes, y vuelve en los errores. Solo se aceptan de 8 a 64 letras, dígitos o guiones; otro valor se reemplaza, para no inyectar datos en los logs.

El proceso de recuperación usa una traza nueva: para seguir una SAGA recuperada, busque su identificador, no el `traceId` original.

**Logs.** JSON con formato `logstash` y el campo `service`. Con `LOG_FORMAT` se cambia el formato.

**Salud.** `GET /api/v1/actuator/health` incluye base de datos y RabbitMQ. Es público y muestra el estado de cada componente; los detalles requieren `ADMIN`. El correo no forma parte de la salud de notificaciones, para que un proveedor caído no reinicie el servicio.

## Contratos HTTP

Se exportan a `docs/openapi/<servicio>.yaml` con `scripts/exportar-openapi.sh`. Endpoints internos, que el Gateway no enruta:

| Servicio | Endpoint | Lo usa |
|---|---|---|
| Monolito | `GET /internal/citizens/{cui}` | Empadronamiento |
| Monolito | `PUT /internal/seat-reservations/{id}` | Empadronamiento |
| Monolito | `DELETE /internal/seat-reservations/{id}` | Empadronamiento |
| Empadronamiento | `GET /internal/elections/{id}/registrations/{cui}` | Votación |

## Cómo demostrar cada caso

La colección de `requests/` reúne estos casos por flujo, y `scripts/probar.sh` la ejecuta contra el sistema en marcha. Requiere el perfil `demo` recién sembrado, que usa por defecto un RENAP simulado (`RENAP_MODE=stub`). La elección `DEMO-2028` (`70000000-0000-0000-0000-000000000002`) está programada y admite empadronamientos hasta el 31 de diciembre de 2027. Ejecute las peticiones por el Gateway, salvo que se indique otra cosa.

Los ciudadanos ficticios son `20000000000NN`:

| CUI | Comportamiento |
|---|---|
| 01 a 20 | Municipio 0101 |
| 21 a 35 | Municipio 0102 |
| 36 a 50 | Municipio 0201; su única mesa tiene 2 lugares |
| 90 | Inhabilitado |
| 91 | Menor de edad |
| 98 | RENAP no disponible |
| 99 | Falla el padrón después de reservar |

| Caso | Cómo provocarlo | Qué comprobar |
|---|---|---|
| SAGA exitosa | Empadronar a 01 | 201; SAGA `COMPLETADA`; `registered` sube en 1 |
| SAGA compensada | Empadronar a 99 | 503 con `sagaState: COMPENSADA`; `registered` no cambia; la reserva queda `LIBERADA` |
| Sin cupo | Empadronar a 36, 37 y 38 | El tercero recibe 409 `SIN_CUPO` |
| No elegible | Empadronar a 90 o 91 | 400 `NO_ELEGIBLE` |
| Repetición | Empadronar de nuevo a 01 | 409, sin una ejecución nueva |
| Circuito abierto por RENAP | Empadronar dos veces a 98 | 503; `monolito-renap` en `OPEN`; pasados 15 s, `HALF_OPEN` |
| Circuito al detener un servicio | Detener el monolito y empadronar dos veces a 02 | 503 y circuito `OPEN`. Al iniciarlo y pasar 15 s, dos empadronamientos correctos lo cierran |
| Liberación pendiente | Detener el monolito mientras reserva | `COMPENSANDO`; al volver, `COMPENSADA` en unos 35 s |
| Evento duplicado | Publicar dos veces el mismo cuerpo en la cola de un consumidor | Log `Duplicate event ignored`; una fila en `processed_event` |
| Mensaje a la DLQ | Publicar en `monolito.resultados` un evento con una elección inexistente | Unos 15 s después aparece en `monolito.resultados.dlq` |
| 401 directo | Llamar a un servicio por su puerto, sin token | 401 en Problem Details |
| 403 directo | Llamar a `/internal/**` con un token de usuario | 403 en Problem Details |
| Correo caído | Detener el servidor de correo y empadronar | El empadronamiento sigue en 201; la notificación acumula intentos y queda `FALLIDA` |
| Votar y escrutar | Adelantar los relojes de prueba, abrir, votar y cerrar | Una segunda papeleta recibe 409; los resultados aparecen tras el cierre |

El token para los CUI se obtiene al iniciar sesión con su cuenta de demostración. El inicio de sesión lo atiende el monolito: obténgalo **antes** de detenerlo.

**Fechas.** El reloj electoral se mueve con `PUT` (rol `ADMIN`) en cada servicio que use fechas: `/api/v1/test/clock` (monolito), `/api/v1/test/clock/empadronamiento` y `/api/v1/test/clock/votacion`. Mueva los tres. Está activo en el perfil `demo` y no existe en `prod`. No afecta a la vigencia de los tokens ni a los plazos de la SAGA.

Solo puede haber una elección sin publicar. Para crear otra, termine antes `DEMO-2028`.

## Evidencias

Ejecución del 26 de diciembre de 2026, en Compose y con el perfil `demo` recién sembrado:

| Caso | Evidencia |
|---|---|
| Gateway y servicios registrados en Eureka | [Captura](evidencias/eureka.png) |
| Colas, consumidores y DLQ en RabbitMQ | [Captura](evidencias/rabbitmq.png) |
| Correos enviados | [Captura](evidencias/correos.png) |
| Registro de notificaciones con estado e intentos | [Captura](evidencias/notificaciones.png) y [respuesta completa](evidencias/notificaciones.json) |
| SAGA exitosa, compensada y rechazada, paso a paso | [Respuesta del servicio](evidencias/sagas.json) |
| Todos los flujos, con los casos negativos, el evento duplicado y el circuito | [Salida de la colección](evidencias/coleccion.txt) |
| Circuito abierto al detener el monolito y recuperado al iniciarlo | [Salida](evidencias/circuito.txt) |
| Una misma traza en varios servicios | [Líneas de log](evidencias/traza.txt) |
| Migración de los datos del Proyecto 1 | [Salida del ensayo](evidencias/migracion-datos.txt) |
