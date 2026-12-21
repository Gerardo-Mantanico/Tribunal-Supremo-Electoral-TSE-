# 10 · Consistencia y privacidad del voto

Este documento alimenta directamente la sección del manual técnico "Modelo de consistencia y privacidad del voto".

## 10.1 Una sola papeleta por ciudadano (aun con solicitudes simultáneas)

**Mecanismo:** la garantía descansa en la **base de datos**, no en la aplicación.

```
POST /api/elections/{code}/vote
  BEGIN
    1. validar estado ABIERTA y ahora < cierre (lee elección)
    2. validar que existe empadronamiento del ciudadano (y su municipio asignado)
    3. validar selecciones: 1 por cargo, candidaturas ∈ papeleta (presidencia + alcaldía del municipio) o BLANCO
    4. INSERT INTO voting.participation (election_id, citizen_cui, table_id, voted_on)   -- PK (election, cui)
         └─ si viola PK  → 409 "El ciudadano ya votó"
    5. INSERT INTO voting.ballot (id uuid aleatorio, election_id, municipality_code)
    6. INSERT INTO voting.selection (...) × 2
  COMMIT
```

- Dos solicitudes simultáneas del mismo ciudadano: ambas pasan los pasos 1–3, pero **solo un `INSERT` en `participation` triunfa**; el otro falla con `DataIntegrityViolationException` → se traduce a **409** y su transacción revierte (no se crea papeleta).
- Participación y papeleta se confirman **en la misma transacción** ⇒ atomicidad: no puede existir una sin la otra.
- Reintentos tras éxito: `participation` ya existe → 409 (sin idempotencia, como exige el enunciado).
- Papeleta inmutable: sin endpoints `PUT/PATCH/DELETE`; opcionalmente un `TRIGGER` que rechace `UPDATE/DELETE` sobre `voting.ballot` y `voting.selection`.
- Prueba obligatoria (Testcontainers): lanzar N hilos con el mismo ciudadano → exactamente 1 éxito y N−1 respuestas 409; `count(participation)=1`, `count(ballot)=1`.

## 10.2 Capacidad de mesa bajo concurrencia

- (v2) Sobre `registration.table_slot`: `UPDATE ... SET occupied = occupied + 1 WHERE occupied < capacity` es atómico a nivel de fila; más un `CHECK (occupied <= capacity)` como cinturón de seguridad.
- Si se usa `SELECT ... FOR UPDATE SKIP LOCKED` para elegir mesa, tener en cuenta que bajo contención extrema puede rechazar por "sin cupo" mientras otra transacción aún no confirma; para esta simulación es aceptable, o se reintenta una vez.
- Ocupar puesto + insertar `voter_registration` en la **misma transacción**; si falla el insert (p. ej. `UNIQUE(election, cui)`), el rollback devuelve el cupo.
- Prueba obligatoria: mesa de capacidad K, N > K ciudadanos concurrentes → exactamente K registrados, `occupied = K`.

## 10.3 Privacidad: nadie puede relacionar ciudadano con selecciones

| Riesgo | Mitigación |
|---|---|
| FK o columna que enlace `participation` ↔ `ballot` | No existe ninguna; esquema mostrado en `08` |
| `ballot.id` secuencial → orden de inserción correlaciona con orden de `participation` | **UUID v4 aleatorio** generado en la app (`UUID.randomUUID()` con `SecureRandom`) |
| Marca de tiempo exacta en ambas tablas | `ballot` **sin** `created_at`; `participation` solo guarda **fecha** (`voted_on date`) |
| `ballot.table_id` | No se guarda mesa en la papeleta (solo `municipality_code`, necesario para escrutinio) |
| Logs | **Nunca** loguear selecciones, ni CUI junto a ids de papeleta; los logs de voto solo dicen "voto aceptado en elección X" |
| Eventos | `VoteCast` no se publica con selecciones ni con ballot id; si existe, solo lleva `electionId` y `municipality` |
| Correos | No se envía correo de voto; el de empadronamiento no incluye preferencias |
| Reportes | Participación se agrega por ámbito; resultados por candidatura se derivan solo de `selection` |
| Auditoría de BD | Roles de BD: la app es la única con acceso; el módulo `voting` es dueño de ambas tablas pero ningún query hace *join* entre ellas |
| Orden físico en disco / `ctid` | Riesgo teórico; documentarlo como limitación aceptada en la simulación |
| Municipios muy pequeños (1 votante) | Limitación inherente al ámbito municipal; documentar |

**Test de privacidad sugerido:** un test (ArchUnit o consulta a `information_schema`) que verifique que ninguna tabla de `voting.ballot|selection` tiene columnas `cui|citizen|table_id`, y que no hay FK entre `participation` y `ballot`.

## 10.4 Consistencia en otras operaciones

| Operación | Garantía |
|---|---|
| Registrar partido | `UNIQUE` parciales (nombre, siglas, representante) en BD |
| Candidatura | `UNIQUE` parciales (persona, presidencia por partido, alcaldía por partido+municipio) |
| Transición de estado de elección | Columna `version` (optimistic locking) + validación de condición dentro de la transacción; solo una elección activa por índice único parcial |
| Cierre y escrutinio | Misma transacción: estado CERRADA + conteo; si el conteo falla, la elección sigue ABIERTA |
| Publicación definitiva | Misma transacción: `DEFINITIVO` + elección `PUBLICADA` |
| Revisión | Cambio de estado + historial en una transacción; correo después del commit |
| Votos tardíos vs cierre | El voto valida `ahora < cierre` y estado ABIERTA leyendo la elección **con `SELECT` en la misma transacción**; el cierre cambia a CERRADA con versión → race resuelta por *locking* optimista/pesimista (`FOR SHARE` en voto, `FOR UPDATE` en cierre) |
