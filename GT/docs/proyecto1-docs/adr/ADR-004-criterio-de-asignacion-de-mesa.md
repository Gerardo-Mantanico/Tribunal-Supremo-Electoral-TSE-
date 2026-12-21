# ADR-004 · Criterio de asignación de mesa

- **Estado:** Aceptado · **Fecha:** 2026-12-15

## Contexto
La asignación debe elegir una mesa **con capacidad disponible del municipio de residencia** del ciudadano, con "un criterio definido por el estudiante", sin exceder capacidad aun con concurrencia.

## Alternativas
1. **Llenado secuencial** (primera mesa con cupo ordenada por código de centro y mesa).
2. **Balanceo** (mesa con menor ocupación relativa).
3. **Aleatorio** entre mesas con cupo.

## Decisión
**Llenado secuencial**: determinista, simple de probar y compatible con un bloqueo pesimista de las mesas con cupo (`SELECT … FOR UPDATE`). El balanceo cambia el orden de selección pero la garantía de capacidad se mantiene igual (mismo bloqueo); puede adoptarse después sin tocar el dominio porque el criterio vive detrás de el puerto `TableSlotRepository`.

## Consecuencias
- (+) Pruebas deterministas, menos contención al inicio.
- (−) Concentra ciudadanos en las primeras mesas; documentarlo.
- La garantía de no sobrecupo **no depende del criterio**, sino del bloqueo `FOR UPDATE` y del `CHECK (occupied <= capacity)`.
