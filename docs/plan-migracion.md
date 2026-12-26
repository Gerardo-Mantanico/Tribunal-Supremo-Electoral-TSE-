# Plan de migración: del monolito a los servicios

Estado al 26 de diciembre de 2026. Entrega: 29 de diciembre de 2026, 23:59. Rama: `proyecto2-microservicios`.

El [manual técnico](manual-tecnico.md) describe el resultado; los [ADR](adr/), las decisiones.

## Qué salió y qué se quedó

| Parte del Proyecto 1 | Destino |
|---|---|
| Cuentas, inicio de sesión, RENAP y territorio | Se queda |
| Elecciones, centros, mesas, partidos, candidaturas y archivos | Se queda |
| Ocupación de las mesas | Se queda, pero pasa del módulo de padrón al de mesas |
| Reporte de ocupación | Se queda |
| Padrón | `empadronamiento-service` |
| Papeleta, voto y participación | `votacion-service` |
| Escrutinio y publicación de resultados | `votacion-service` |
| Notificaciones y correo | `notificaciones-service` |

En el monolito, las llamadas directas a los módulos extraídos se sustituyeron por eventos, y se agregaron los endpoints internos de ciudadanos y reservas.

## Fases

| Fase | Contenido | Estado |
|---|---|---|
| 1. Preparar el monolito | Separar la ocupación, eventos, credencial de servicio, trazas, retirar módulos extraídos | **Terminada.** `./mvnw verify` sin errores |
| 2. Empadronamiento | Padrón, SAGA, compensación, resiliencia | **Terminada.** `./mvnw verify`: 23 pruebas |
| 3. Votación | Copias locales, voto, escrutinio, publicación | **Terminada.** `./mvnw verify`: 47 pruebas |
| 4. Notificaciones | Consumo, reintentos, consulta | **Terminada.** `./mvnw verify`: 15 pruebas |
| 5. Gateway y Eureka | Rutas, JWT, registro | **Terminada.** `./mvnw verify`: 48 pruebas del Gateway y 1 de Eureka |
| 6. Despliegue | Compose, Dockerfiles, imágenes en Docker Hub | Imágenes construidas y Compose arranca desde cero con todo sano. **Falta publicar en Docker Hub** |
| 7. Datos del Proyecto 1 | Copiar cada esquema a su base | **Terminada.** Ensayada con el esquema y las semillas de `main`: los totales coinciden |
| 8. Validación y entrega | Flujo completo, OpenAPI, colección, evidencias, README | **Terminada.** La colección completa pasa; ver [evidencias](evidencias/) |

## Requisitos y demostración

**Probado** significa que lo cubre una prueba automática que pasa, la colección ejecutada contra Compose, o ambas.

| Requisito | Dónde se cumple | Cómo se demuestra | Estado |
|---|---|---|---|
| Al menos dos servicios extraídos, y notificaciones | Carpetas de cada servicio; [ADR-01](adr/01-extraccion-de-servicios.md) | Panel de Eureka | Probado |
| Capacidad de mesas en el monolito | `GT`, `gestion/domain/TableOccupancy` | Reporte de ocupación | Probado |
| Base y credenciales por servicio | `infra/postgres/01-bases.sh` | Listar bases y usuarios | Probado |
| Límites entre módulos | `ModuleBoundaryTest`, `CleanArchitectureTest` | Pruebas | Probado |
| Dominio rico | `TableOccupancy`, `SeatReservation`, `RegistrationSaga` | `DomainModelTest`, `RegistrationSagaTest` | Probado |
| SAGA persistida y consultable | `registration.saga`, `/registration-sagas` | Consultar como ciudadano y administrador | Probado |
| Compensación demostrable | `DemoRegistrationFault`, solo en `demo` | CUI 2000000000099 | Probado |
| Compensación idempotente | `SeatReservationHandler` | `repeatedReservationsAndReleasesCountOnlyOnce` | Probado |
| Reserva incierta | Orquestador y `SeatReservation.releasedBeforeReserving` | `reservationArrivingAfterItsReleaseTakesNoSeat` | Probado |
| Capacidad con concurrencia | Bloqueo de fila y `CHECK` | `concurrentReservationsNeverExceedTableCapacity` | Probado |
| Voto en una transacción | `CastVoteHandler` | Votos simultáneos | Probado |
| Escrutinio al cerrar | `CloseElectionHandler` de votación | Cerrar y consultar resultados | Probado |
| Resultados definitivos → `PUBLICADA` | `PublishResultsHandler` y `FinalResultsPublishedListener` | Publicar y consultar la elección | Probado |
| Privacidad del voto | [Manual](manual-tecnico.md#privacidad-del-voto) | Revisar tablas, eventos y logs | Probado |
| Notificaciones con reintentos | `DispatchNotificationsHandler` | Detener el correo | Probado |
| Seis eventos mínimos | [Catálogo](manual-tecnico.md#catálogo) | Colas en RabbitMQ | Probado |
| Consumidores idempotentes | `IdempotentEventConsumer` | `duplicatedEventIsAppliedOnce` | Probado |
| Publicar tras confirmar | `messaging.outbox_event` | `eventsAreSentOnlyWhenTheTransactionCommits` | Probado |
| Tiempos límite y reintentos | `ResilientCaller` | `businessRejectionsAreNotRetried` | Probado |
| CircuitBreaker y otro patrón | `MonolithClientConfiguration` (circuito y bulkhead) | `openCircuitAnswersWithoutCallingAndRecovers` | Probado |
| Gateway como única entrada | `gateway/` | `/internal/**` no enruta | Probado |
| Cada servicio valida credenciales | `SecurityConfiguration` | `InternalApiSecurityTest` | Probado |
| Credencial de servicio | `ServiceTokens`, `JwtAuthenticationFilter` | `serviceCredentialCannotUseUserEndpoints` | Probado |
| Trazas por HTTP y RabbitMQ | `TraceContext` | Buscar un `traceId` en varios logs | Probado |
| Salud con base y RabbitMQ | Actuator | `/actuator/health` | Probado |
| Dockerfiles y Compose | `compose.yaml` y cada carpeta | Arranque desde cero | Probado |
| Imágenes versionadas | Docker Hub, `scripts/imagenes.sh` | Arranque con las imágenes | Construidas; falta publicarlas |
| OpenAPI por servicio | `docs/openapi/` | Archivos exportados | Probado |
| Colección por flujo | `requests/` | `scripts/probar.sh` | Probado |
| Datos de demostración | `db/demo` de cada servicio | Arrancar con el perfil `demo` | Probado |

## Riesgos

1. **Eventos detenidos por una cola que no existe.** Un evento sin destinatario bloquea a los siguientes del mismo productor. Hay que arrancar todos los consumidores antes de operar.
2. **Mensajes en DLQ.** Un `EleccionProgramada` que no se procese impide el empadronamiento o la votación. Revise las DLQ después de cada transición.
3. **El monolito es un punto único** para iniciar sesión y empadronarse. No lo es para votar con una sesión ya iniciada.
4. **Copias de la plataforma desactualizadas.** Ejecute `scripts/copiar-plataforma.py` y revise la diferencia antes de publicar.
5. **Migración de datos ensayada solo con datos de demostración.** No borre los esquemas viejos hasta validar el resultado. Mientras existan, la base del monolito conserva una copia del padrón y de los votos del Proyecto 1.

## Orden de despliegue

Compose resuelve el orden con sus comprobaciones de salud: `./scripts/crear-env.sh && docker compose up --build --detach --wait`. Si se despliega pieza por pieza:

1. PostgreSQL, RabbitMQ y MinIO. Crear cuatro bases con usuarios distintos.
2. Eureka.
3. Empadronamiento, votación y notificaciones: crean sus colas y tablas.
4. Monolito: crea `monolito.resultados` y empieza a publicar.
5. Gateway, cuando los demás estén saludables.

Compruebe antes de abrir el tráfico:

- Los servicios figuran en Eureka y su salud está en `UP`.
- Existen todas las colas del [catálogo](manual-tecnico.md#catálogo).
- `messaging.outbox_event` no tiene eventos pendientes.

### Con datos del Proyecto 1

1. Detenga el sistema anterior y haga una copia de seguridad con `pg_dump`.
2. Arranque solo PostgreSQL y restaure la copia en la base `monolito`, que debe estar vacía.
3. Arranque todo con `PERFIL=prod`. Cada servicio crea sus tablas y `venues/V2` copia la ocupación.
4. Ejecute `scripts/migrar-datos-p1.sh`. Reparte padrón, votación, resultados y notificaciones; se niega a escribir en una base con datos y compara totales al terminar.
5. Compare la ocupación con el padrón usando las [consultas del manual](manual-tecnico.md#comprobar-la-consistencia).

No abra el tráfico entre los pasos 3 y 5: el script exige que las bases de destino estén vacías. Los comandos exactos están en la cabecera del script.

El script copia también las elecciones ya programadas o abiertas, porque su evento `EleccionProgramada` no volverá a publicarse. Aun así, conviene migrar sin elecciones en curso. Los avisos que estaban `PENDIENTE` se envían al migrar.

## Retorno

| Momento | Cómo volver |
|---|---|
| Falla un servicio extraído | Volver a su imagen anterior; los eventos esperan en su cola |
| Falla el monolito nuevo, sin operaciones nuevas | Arrancar la imagen del Proyecto 1 con la copia de seguridad |
| Ya hubo empadronamientos o votos nuevos | No hay retorno automático: esos datos solo están en las bases nuevas. Corregir hacia adelante |

La copia de seguridad es necesaria porque el monolito nuevo aplica migraciones a la base original.
