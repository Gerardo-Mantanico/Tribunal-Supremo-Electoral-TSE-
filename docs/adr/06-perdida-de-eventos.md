# ADR-06: Pérdida de eventos y outbox ligero

Estado: aceptado · Diciembre de 2026

## Contexto

Los eventos se publican después de confirmar la transacción local. Si el servicio cae entre la confirmación y la publicación, el evento se pierde. Perder `EleccionCerrada` dejaría una elección sin escrutinio; perder `EmpadronamientoConfirmado`, a un ciudadano sin aviso.

## Opciones

1. **Publicar tras confirmar y aceptar el riesgo.** Mínimo código; requiere detectar y reenviar a mano.
2. **Publicar dentro de la transacción.** Si luego se revierte, se anuncia algo que no ocurrió.
3. **Outbox ligero:** guardar el evento en una tabla dentro de la transacción y enviarlo después desde el mismo servicio.
4. **Captura de cambios (Debezium):** robusta, pero añade infraestructura desproporcionada.

## Decisión

Opción 3, aunque el enunciado no la exige: cuesta una tabla y un proceso por servicio, y elimina la pérdida en ese intervalo.

- `EventPublisher.publish` exige una transacción activa e inserta en `messaging.outbox_event`.
- Al confirmarse, el envío se intenta de inmediato en otro hilo. Un sondeo cada 2 s recupera lo pendiente.
- Un evento se marca publicado solo si RabbitMQ lo confirma (máximo 5 s) y alguna cola lo recibe.
- Se envía en orden de inserción y se detiene en el primer fallo. Un bloqueo consultivo evita que dos instancias envíen a la vez.
- Los mensajes y las colas son persistentes.
- Los eventos publicados se borran a los 7 días, porque algunos llevan datos personales.

Los consumidores registran el identificador en `messaging.processed_event` en la misma transacción que su efecto. Un duplicado se ignora; si el efecto falla, el registro también se revierte.

## Consecuencias

- La entrega es «al menos una vez»: si el servicio cae tras la confirmación de RabbitMQ y antes de marcar el evento, se envía de nuevo y el consumidor lo descarta.
- **Un evento sin cola bloquea a los siguientes del mismo servicio.** Es deliberado, para no perderlo, pero en el primer arranque los eventos esperan hasta que cada consumidor cree su cola. Se detecta con `last_error` en la tabla.
- Si la cola existe con otros enlaces, basta con que una reciba el evento para marcarlo publicado: hay que arrancar todos los consumidores antes de operar.
- El orden se garantiza dentro de una elección, porque sus transiciones son sucesivas y votación las recibe en una sola cola con un único consumidor activo. Entre transacciones simultáneas no hay orden estricto.
- Sigue existiendo pérdida si se pierde la base de datos o el almacenamiento de RabbitMQ.
- Un mensaje que agota sus reintentos va a la DLQ y requiere [reproceso manual](../manual-tecnico.md#reprocesar-un-mensaje-de-la-dlq).
