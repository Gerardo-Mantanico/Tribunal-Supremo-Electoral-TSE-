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
| 1. Preparar el monolito | Separar la ocupación, eventos, credencial de servicio, trazas, retirar módulos extraídos | Escrita. `./mvnw verify` terminó sin errores |
| 2. Empadronamiento | Padrón, SAGA, compensación, resiliencia | Escrita. **Última ejecución conocida: 21 pruebas, 2 con fallo**, en corrección |
| 3. Votación | Copias locales, voto, escrutinio, publicación | Código en curso; sin ejecución verificada |
| 4. Notificaciones | Consumo, reintentos, consulta | Código en curso; sin ejecución verificada |
| 5. Gateway y Eureka | Rutas, JWT, registro | Pendiente: aún sin código fuente |
| 6. Despliegue | Compose, Dockerfiles, imágenes en Docker Hub | `compose.yaml` y Dockerfiles escritos; sin arrancar |
| 7. Datos del Proyecto 1 | Copiar cada esquema a su base | Escrita (`venues/V2` y `scripts/migrar-datos-p1.sh`); sin ensayar |
| 8. Validación y entrega | Flujo completo, OpenAPI, colección, evidencias, README | Colección escrita; lo demás, pendiente |

## Requisitos y demostración

Estados: **Probado** (hay una prueba automática y la suite pasó), **Escrito** (código leído, sin verificación final) y **Pendiente** (en construcción o sin comprobar).

| Requisito | Dónde se cumple | Cómo se demuestra | Estado |
|---|---|---|---|
| Al menos dos servicios extraídos, y notificaciones | Carpetas de cada servicio; [ADR-01](adr/01-extraccion-de-servicios.md) | Panel de Eureka | Pendiente |
| Capacidad de mesas en el monolito | `GT`, `gestion/domain/TableOccupancy` | Reporte de ocupación | Probado |
| Base y credenciales por servicio | `infra/postgres/01-bases.sh` | Listar bases y usuarios | Escrito |
| Límites entre módulos | `ModuleBoundaryTest`, `CleanArchitectureTest` | Pruebas | Probado en el monolito |
| Dominio rico | `TableOccupancy`, `SeatReservation`, `RegistrationSaga` | `DomainModelTest`, `RegistrationSagaTest` | Probado en el monolito; escrito en empadronamiento |
| SAGA persistida y consultable | `registration.saga`, `/registration-sagas` | Consultar como ciudadano y administrador | Escrito |
| Compensación demostrable | `DemoRegistrationFault`, solo en `demo` | CUI 2000000000099 | Escrito |
| Compensación idempotente | `SeatReservationHandler` | `repeatedReservationsAndReleasesCountOnlyOnce` | Probado |
| Reserva incierta | Orquestador y `SeatReservation.releasedBeforeReserving` | `reservationArrivingAfterItsReleaseTakesNoSeat` | Probado en el monolito; ver el riesgo 1 |
| Capacidad con concurrencia | Bloqueo de fila y `CHECK` | `concurrentReservationsNeverExceedTableCapacity` | Probado |
| Voto en una transacción | `CastVoteHandler` | Votos simultáneos | Escrito |
| Escrutinio al cerrar | `CloseElectionHandler` de votación | Cerrar y consultar resultados | Escrito |
| Resultados definitivos → `PUBLICADA` | `PublishResultsHandler` y `FinalResultsPublishedListener` | Publicar y consultar la elección | Escrito |
| Privacidad del voto | [Manual](manual-tecnico.md#privacidad-del-voto) | Revisar tablas, eventos y logs | Escrito; pendiente revisar los logs reales |
| Notificaciones con reintentos | `DispatchNotificationsHandler` | Detener el correo | Escrito |
| Seis eventos mínimos | [Catálogo](manual-tecnico.md#catálogo) | Colas en RabbitMQ | Escrito |
| Consumidores idempotentes | `IdempotentEventConsumer` | `duplicatedEventIsAppliedOnce` | Probado en el monolito |
| Publicar tras confirmar | `messaging.outbox_event` | `eventsAreSentOnlyWhenTheTransactionCommits` | Probado |
| Tiempos límite y reintentos | `ResilientCaller` | `businessRejectionsAreNotRetried` | Escrito |
| CircuitBreaker y otro patrón | `MonolithClientConfiguration` (circuito y bulkhead) | `openCircuitAnswersWithoutCallingAndRecovers` | Escrito |
| Gateway como única entrada | `gateway/` | `/internal/**` no enruta | Pendiente |
| Cada servicio valida credenciales | `SecurityConfiguration` | `InternalApiSecurityTest` | Probado en el monolito |
| Credencial de servicio | `ServiceTokens`, `JwtAuthenticationFilter` | `serviceCredentialCannotUseUserEndpoints` | Probado en el monolito |
| Trazas por HTTP y RabbitMQ | `TraceContext` | Buscar un `traceId` en varios logs | Escrito |
| Salud con base y RabbitMQ | Actuator | `/actuator/health` | Escrito; pendiente en Compose |
| Dockerfiles y Compose | `compose.yaml` y cada carpeta | Arranque desde cero | Escrito |
| Imágenes versionadas | Docker Hub, `scripts/imagenes.sh` | Arranque con las imágenes | Pendiente |
| OpenAPI por servicio | `docs/openapi/` | Archivos exportados | Pendiente |
| Colección por flujo | `requests/` | `scripts/probar.sh` | Escrito; sin ejecutar |
| Datos de demostración | `db/demo` de cada servicio | Arrancar con el perfil `demo` | Probado en el monolito |

Las pruebas de empadronamiento figuran como «Escrito» hasta que su suite completa pase, y las de votación y notificaciones, hasta que se ejecuten.

## Riesgos

1. **Lugar retenido por una reserva tardía.** Si el primer intento de reserva agota su tiempo sin haberse atendido y el reintento recibe un rechazo (por ejemplo, sin cupo), la SAGA termina `FALLIDA` sin liberar. Si el primer intento se atiende después y para entonces hay cupo, ese lugar queda ocupado sin empadronamiento. Es improbable, pero incumple la regla. Se corrige liberando también ante un rechazo si algún intento anterior quedó incierto. **Abierto.**
2. **Rechazo inesperado al consultar al ciudadano.** Un 401 o 403 del monolito, por ejemplo por un secreto mal configurado, no se traduce a un fallo: la petición espera 8 s, responde 202 y la recuperación la cierra a los 30 s como `INTERRUMPIDA`. **Abierto.**
3. **Eventos detenidos por una cola que no existe.** Un evento sin destinatario bloquea a los siguientes del mismo productor. Hay que arrancar todos los consumidores antes de operar.
4. **Mensajes en DLQ.** Un `EleccionProgramada` que no se procese impide el empadronamiento o la votación. Revise las DLQ después de cada transición.
5. **El monolito es un punto único** para iniciar sesión y empadronarse. No lo es para votar con una sesión ya iniciada.
6. **Copias de la plataforma desactualizadas.** Ejecute `scripts/copiar-plataforma.py` y revise la diferencia antes de publicar.
7. **Migración de datos sin ensayar.** No borre los esquemas viejos hasta validar el resultado. Mientras existan, la base del monolito conserva una copia del padrón y de los votos del Proyecto 1.
8. **Reloj de prueba desactivado en Compose.** Los flujos 05 y 06 de la colección mueven el reloj, pero Compose lo desactiva salvo que se defina `APP_TESTING_CLOCK_ENABLED=true`. **Abierto.**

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
