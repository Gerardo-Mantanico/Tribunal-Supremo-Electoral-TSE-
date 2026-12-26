# ADR-05: Padrón, copias locales y estrategia de datos

Estado: aceptado · Diciembre de 2026

## Contexto

Cada servicio tiene su base, sus credenciales y sus migraciones; nadie lee tablas ajenas. Empadronamiento necesita las fechas de la elección. Votación necesita el estado de la elección, la papeleta y saber quién está empadronado y en qué municipio. Además, hay datos del Proyecto 1 en una sola base.

## Opciones

Para que votación conozca el padrón:

1. **Consulta HTTP en cada voto.** Siempre actual, pero nadie vota si empadronamiento está caído.
2. **Copia local alimentada por `EmpadronamientoConfirmado`.** Votación funciona sola, pero un evento retrasado impediría votar a un ciudadano empadronado.
3. **Copia local con respaldo HTTP** cuando el ciudadano no aparece en ella.

Para los datos del Proyecto 1:

1. Compartir la base y separar por esquemas: prohibido por el enunciado.
2. Empezar sin datos: pierde el historial.
3. Copiar cada esquema a la base de su nuevo dueño y conservar el origen hasta validar.

## Decisión

**Padrón en votación:** opción 3.

- La copia guarda CUI, elección, centro, mesa, departamento, municipio y fecha de registro. No guarda el correo.
- Si falta un ciudadano, se consulta a empadronamiento con tiempo límite, reintentos y circuito, y el resultado se guarda.
- Si el respaldo no responde, se contesta 503 o 504. No se asume que el ciudadano no está empadronado.

**Vigencia de las copias:**

| Copia | Dueño | Se actualiza con | ¿Puede quedar obsoleta? |
|---|---|---|---|
| Elección, en empadronamiento | Monolito | `EleccionProgramada` | No. Las fechas solo cambian en `CONFIGURACION`, antes del evento |
| Elección y papeleta, en votación | Monolito | `EleccionProgramada`, `EleccionAbierta`, `EleccionCerrada` | El contenido no; el estado puede retrasarse lo que tarde el evento |
| Padrón, en votación | Empadronamiento | `EmpadronamientoConfirmado` | No. No existe la baja de un empadronamiento; solo puede faltar, y lo cubre el respaldo |

Empadronamiento no recibe `EleccionAbierta`. Su límite es `registrationDeadline`, y el monolito rechaza reservas si la elección ya no está `PROGRAMADA`.

**Datos del Proyecto 1:** opción 3.

- La base del Proyecto 1 se restaura en la nueva base `monolito`.
- La migración `venues/V2` copia `registration.table_slot` a `venues.table_occupancy`, si existe.
- `scripts/migrar-datos-p1.sh` lleva el padrón a empadronamiento; la participación, las papeletas y los resultados, a votación; las notificaciones, a su servicio. Cada carga es una transacción y no escribe sobre datos existentes.
- Votación recibe además las copias que normalmente llegarían por eventos: elecciones, papeleta y padrón.
- Los esquemas viejos no se borran: son la vía de retorno. Eliminarlos es un paso posterior y manual.

## Consecuencias

- La jornada de votación no depende de que empadronamiento esté disponible, salvo para ciudadanos que falten en la copia.
- Hasta que se borren los esquemas viejos, el monolito conserva una copia del padrón y de los votos del Proyecto 1.
- El CUI y la mesa quedan en dos servicios. Es el dato mínimo para validar un voto.
- Entre bases no hay llaves foráneas. La correspondencia se comprueba con las consultas del [manual](../manual-tecnico.md#comprobar-la-consistencia).
- Las inscripciones del Proyecto 1 no tienen una fila en `venues.seat_reservation`; solo cuentan en la ocupación. No afecta, porque nunca se liberan.
