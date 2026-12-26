# ADR-01: Extracción de servicios

Estado: aceptado · Diciembre de 2026

## Contexto

El Proyecto 1 es un monolito modular con una sola base de datos. El empadronamiento y la votación concentran el tráfico en periodos distintos, y el correo depende de un proveedor cuyos fallos no deben afectar a los trámites. El enunciado del Proyecto 2 exige sacar el padrón y la votación, crear un servicio de notificaciones y dejar la ocupación de las mesas en el monolito.

En el Proyecto 1 la ocupación (`registration.table_slot`) estaba junto al padrón (`registration.voter_registration`), y ambos se confirmaban en una transacción local.

## Opciones

1. **Un servicio con padrón y votación.** Evita replicar el padrón, pero une dos cargas con picos distintos y guarda en una misma base la identidad del ciudadano, su mesa y las papeletas.
2. **Empadronamiento, votación y notificaciones separados.** Cada uno escala, falla y se despliega solo. A cambio, votación necesita obtener el padrón de otro servicio.
3. **Extraer además archivos, RENAP o identidad.** Más piezas que operar, sin una carga propia que lo justifique.

## Decisión

Opción 2. Quedan cuatro aplicaciones de negocio:

| Servicio | Se queda con | Razón |
|---|---|---|
| `monolito-electoral` | Usuarios, RENAP, elecciones, centros, mesas y su ocupación, partidos, candidaturas, archivos y reporte de ocupación | Cambian juntos durante la configuración de la elección |
| `empadronamiento-service` | Padrón y SAGA | Pico antes de la fecha límite; coordina a otros |
| `votacion-service` | Participación, papeletas, escrutinio y resultados | Pico el día de la elección; exige aislamiento por privacidad |
| `notificaciones-service` | Registro y envío de correos | Depende de un proveedor externo lento o caído |

RENAP se queda en el monolito porque el autorregistro y los catálogos territoriales también lo usan: así hay un solo cliente y un solo lugar con sus credenciales. Empadronamiento consulta `GET /internal/citizens/{cui}`.

La ocupación pasó del módulo de padrón al módulo `gestion` (`venues.table_occupancy` y `venues.seat_reservation`), junto a las mesas.

### Por qué se duplica el código técnico

Seguridad, trazas, mensajería y clientes HTTP están copiados en cada servicio, en su paquete `platform`. Una librería compartida obligaría a publicar un artefacto antes de compilar cualquier servicio y a actualizarlos a la vez. `scripts/copiar-plataforma.py` copia la versión de referencia: el código común sale del monolito y los clientes HTTP salen de empadronamiento. **Solo se comparte código técnico, nunca el modelo de dominio ni las clases de los eventos**: cada consumidor declara los campos que usa.

## Consecuencias

- Un fallo de votación o de correo no detiene la gestión electoral.
- El empadronamiento ya no puede usar una transacción local: ver [ADR-02](02-saga-orquestada.md).
- El monolito es una dependencia síncrona del empadronamiento: ver [ADR-04](04-resiliencia.md).
- Hay que ejecutar el script cuando cambie la plataforma y confirmar todas las copias. Una corrección aplicada en un solo servicio se perdería en la siguiente copia.
