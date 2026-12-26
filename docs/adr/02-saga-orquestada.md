# ADR-02: SAGA orquestada para el empadronamiento

Estado: aceptado · Diciembre de 2026

## Contexto

Empadronar modifica dos bases: el lugar en la mesa (monolito) y el padrón (empadronamiento). O quedan ambos, o ninguno. Además hay que guardar el estado, los pasos y el motivo de fallo, y resolver las reservas cuyo resultado se desconoce.

## Opciones

| | Orquestación | Coreografía |
|---|---|---|
| Quién decide el siguiente paso | Un componente en empadronamiento | Cada servicio, al reaccionar a eventos |
| Estado consultable | Directo: una fila por ejecución | Hay que reconstruirlo con los eventos |
| Rechazos inmediatos (sin cupo, no elegible) | En la misma respuesta HTTP | Siempre asíncronos |
| Acoplamiento | Empadronamiento conoce el contrato de reservas | El monolito debe conocer los eventos del proceso |
| Eventos adicionales | Ninguno | Al menos solicitud, reserva, rechazo y liberación |
| Disponibilidad | Requiere el monolito disponible | Tolera caídas breves con las colas |

También se descartó la transacción distribuida (2PC): bloquea filas en ambas bases mientras espera y no funciona sobre HTTP.

## Decisión

**Orquestación** desde `empadronamiento-service`, con llamadas HTTP al monolito. Son pocos pasos, con un dueño claro, y el ciudadano espera una respuesta.

- El agregado `RegistrationSaga` decide las transiciones; `RegistrationSagaOrchestrator` solo las ejecuta.
- El estado se guarda **antes** de cada llamada externa. Tras una caída se sabe si pudo existir una reserva.
- El identificador de la SAGA es también el de la reserva y el de la inscripción, lo que hace idempotentes la reserva y la liberación.
- El padrón, el estado `COMPLETADA` y el evento `EmpadronamientoConfirmado` se confirman en una sola transacción local.
- **Reserva incierta:** ante un tiempo agotado, un 5xx o una conexión perdida, siempre se libera. Si la liberación llega antes que la reserva, el monolito guarda la reserva como `LIBERADA` y rechaza la que llegue tarde.
- La liberación se reintenta sin límite. Un proceso de recuperación cierra las ejecuciones abandonadas y nunca las hace avanzar.

### Respuesta al cliente: híbrida

La petición espera hasta `saga.max-wait` (8 s). Si la SAGA termina antes, responde `201` o el error en Problem Details. Si no, responde `202` con `Location: /api/v1/registration-sagas/{id}` y la ejecución continúa. Repetir la solicitud mientras hay una en curso devuelve esa misma ejecución.

## Consecuencias

- El estado se consulta con una lectura, y cada caso se puede provocar de forma determinista.
- Mientras la SAGA no termina, hay un lugar ocupado sin empadronamiento confirmado. La ventana se describe en el [manual técnico](../manual-tecnico.md#ventana-de-consistencia-eventual).
- Sin el monolito no hay empadronamientos nuevos; se responde 503 o 504 y no queda nada a medias.
- Una SAGA interrumpida termina en `FALLIDA` o `COMPENSADA`, no se reanuda: el ciudadano debe repetir la solicitud.
- **Riesgo abierto:** si un intento de reserva se agota y el reintento recibe un rechazo, la SAGA termina como `FALLIDA` sin liberar. Está descrito en [riesgos](../plan-migracion.md#riesgos).
