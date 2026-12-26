# ADR-04: Resiliencia

Estado: aceptado · Diciembre de 2026

## Contexto

El empadronamiento depende del monolito y, a través de él, de RENAP, que está fuera de nuestro control y es más lento. Un RENAP caído no debe impedir reservar ni, sobre todo, **liberar** lugares.

## Opciones

1. **Solo tiempos límite.** Evita esperas infinitas, pero sigue insistiendo contra un servicio caído.
2. **Un circuito por servicio llamado.** Simple, pero los fallos de RENAP abrirían también el circuito de reservas.
3. **Un circuito por tipo de dependencia, más un segundo patrón donde haga falta.**

Como segundo patrón se compararon:

- **Rate limiter:** limita llamadas por segundo, pero no protege los hilos cuando cada llamada tarda más.
- **Fallback:** no hay un dato alternativo válido para la elegibilidad de un ciudadano.
- **Bulkhead:** limita cuántas llamadas lentas hay a la vez.

## Decisión

Opción 3, con Resilience4j. Cada llamada se compone así: `Reintento( Circuito( Bulkhead( llamada ) ) )`.

| Llamada | Circuito | Tiempo de lectura | Bulkhead |
|---|---|---|---|
| Ciudadano (RENAP) | `monolito-renap` | 4 s | 10 simultáneas, sin espera |
| Reservar y liberar | `monolito-mesas` | 2 s | No |

Valores comunes, en `application.properties`:

| Propiedad | Valor |
|---|---|
| `clients.connect-timeout` | 1 s |
| `resilience.max-attempts` | 3 intentos en total |
| `resilience.retry-initial-wait` y `resilience.retry-multiplier` | 200 ms × 2 (esperas de 200 y 400 ms) |
| `resilience.failure-rate-threshold` | 50 % |
| `resilience.sliding-window` | 10 llamadas |
| `resilience.minimum-calls` | 5 |
| `resilience.open-duration` | 15 s, luego pasa solo a semiabierto |
| `resilience.half-open-calls` | 2 |

**Qué se reintenta:** 502, 503, 504, tiempo agotado, conexión rechazada y falta de instancias en Eureka. Un 4xx nunca se reintenta ni cuenta para el circuito: es una decisión de negocio, no un fallo. Las escrituras se reintentan porque son idempotentes: el identificador lo elige quien llama.

**Qué se responde:** 504 si se agotó el tiempo; 503 si el servicio no está disponible, el circuito está abierto o el bulkhead está lleno. Siempre en Problem Details con `traceId`.

Votación usa el mismo cliente para consultar el padrón: circuito `empadronamiento-padron` y `clients.roll.read-timeout` de 2 s.

## Consecuencias

- Un RENAP caído deja intactas las liberaciones pendientes.
- Cada intento cuenta para el circuito: con tres intentos por solicitud, dos solicitudes fallidas bastan para abrirlo.
- Peor caso de la consulta del ciudadano: 3 × (1 + 4) + 0,6 = 15,6 s. Supera los 8 s de espera de la petición, que respondería 202. Debe seguir por debajo de `saga.recovery.stalled-after` (30 s) para que la recuperación no tome una ejecución viva. Si ocurriera, la versión optimista impide que ambas avancen.
- El monolito espera a RENAP hasta 10 s (`http.read-timeout-ms`), más que los 4 s de su llamador. El reintento puede llegar a RENAP con la consulta anterior todavía abierta. Es una lectura, así que solo cuesta carga; bajar `HTTP_READ_TIMEOUT_MS` por debajo de 4000 lo evita.
