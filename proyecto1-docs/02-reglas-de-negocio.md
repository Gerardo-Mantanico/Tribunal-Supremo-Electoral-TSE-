# 02 · Reglas de negocio

## 2.1 Fases de la elección

```
CONFIGURACION ──programar──▶ PROGRAMADA ──abrir──▶ ABIERTA ──cerrar+escrutar──▶ CERRADA ──publicar──▶ PUBLICADA
```

| Origen | Destino | Quién | Condición |
|---|---|---|---|
| CONFIGURACION | PROGRAMADA | Admin | Venció el límite de inscripción de candidaturas; ≥1 candidatura presidencial aprobada; cada municipio con centros tiene ≥1 candidatura a alcaldía aprobada; existe ≥1 centro y cada centro tiene ≥1 mesa |
| PROGRAMADA | ABIERTA | Admin | `ahora >= inicio de jornada` |
| ABIERTA | CERRADA | Admin | `ahora >= cierre de jornada`; se ejecuta el escrutinio (automático) |
| CERRADA | PUBLICADA | Admin | Resultados preliminares ya publicados; se publican los definitivos |

Efectos al programar:
- Las solicitudes en **PENDIENTE** u **OBSERVADO** quedan fuera de la elección.
- Se **congelan** la papeleta y la estructura de centros y mesas.

Solo puede existir **una** elección no PUBLICADA a la vez.

## 2.2 Calendario (campos de la elección)

| Campo | Regla |
|---|---|
| Código | Único |
| Nombre | Obligatorio |
| Límite inscripción partidos | < límite inscripción candidaturas |
| Límite inscripción candidaturas | < límite empadronamiento |
| Límite empadronamiento | ≤ inicio de jornada |
| Inicio de jornada | < cierre. Fecha de referencia para verificar mayoría de edad |
| Cierre de jornada | Obligatorio |
| Estado | Automático, inicia en CONFIGURACION |

Las fechas solo se modifican en CONFIGURACION respetando el orden. Toda elección incluye ambos cargos (presidencia y alcaldía).

## 2.3 Matriz operación × estado

| Operación | CONFIGURACION | PROGRAMADA | ABIERTA | CERRADA | PUBLICADA |
|---|---|---|---|---|---|
| Inscribir/corregir partidos | Hasta el límite | No | No | No | No |
| Inscribir/corregir candidaturas | Hasta el límite | No | No | No | No |
| Revisar solicitudes | Sí | No | No | No | No |
| CRUD centros y mesas | Sí | No | No | No | No |
| Empadronarse | No | Hasta el límite | No | No | No |
| Emitir voto | No | No | Hasta el cierre | No | No |
| Consultar participación | No | No | Sí | Sí | Sí |
| Publicar resultados preliminares | No | No | No | Sí | No |
| Consultar resultados preliminares | No | No | No | Tras su publicación | No |
| Consultar resultados definitivos / PDF | No | No | No | No | Sí |

> Nota: revisar solicitudes **no** está limitado por el plazo de inscripción, solo por el estado CONFIGURACION.

## 2.4 Flujo de revisión (partidos y candidaturas)

| Origen | Destino | Actor | Condición |
|---|---|---|---|
| (nueva) | PENDIENTE | Representante | Dentro del plazo |
| PENDIENTE | APROBADO | Revisor | Elección en CONFIGURACION |
| PENDIENTE | OBSERVADO | Revisor | CONFIGURACION; **motivo obligatorio** |
| PENDIENTE | RECHAZADO | Revisor | CONFIGURACION; **motivo obligatorio** |
| OBSERVADO | PENDIENTE | Representante | Corrección y reenvío dentro del plazo |

- APROBADO y RECHAZADO son estados **finales**.
- Solo se edita en OBSERVADO; todo campo no automático excepto la elección; al reenviar se **revalidan todas** las reglas.
- **Sin transiciones automáticas**: una solicitud OBSERVADA con plazo vencido se queda en OBSERVADO y no participa.
- Se conserva **historial**: estado anterior, nuevo, motivo, fecha, usuario. Se consulta junto al estado actual.
- Cada revisión **notifica por correo** al representante.

## 2.5 Partidos

- Nombre ≤ 100, siglas ≤ 10; únicos entre partidos **activos** de la misma elección (sin distinguir mayúsculas ni espacios al inicio/fin).
- Teléfono: 8 dígitos.
- Logotipo PNG/JPEG ≤ 2 MB (público una vez aprobado). Documentación PDF ≤ 5 MB (privado).
- Un ciudadano **no puede representar más de un partido activo** en la misma elección.

## 2.6 Candidaturas

- Solo partidos **APROBADOS**; elección en CONFIGURACION y antes del límite de candidaturas.
- Cargo: PRESIDENCIA (nacional) o ALCALDIA (municipal).
- Ciudadano candidato: existe y habilitado en RENAP; ≥ 18 años a la fecha de inicio de jornada; **no** es el representante del partido que lo postula; sin otra candidatura activa en la misma elección; puede residir en cualquier municipio.
- Municipio: obligatorio solo para ALCALDIA (debe tener ≥1 centro en la elección); **debe omitirse** para PRESIDENCIA.
- Foto PNG/JPEG ≤ 2 MB (pública al aprobar). Documento legal PDF ≤ 5 MB (privado).
- Por partido y elección: máx. 1 candidatura activa a PRESIDENCIA y 1 a ALCALDIA por municipio.
- Solo las aprobadas entran a la papeleta.

## 2.7 Centros y mesas

- Solo CRUD en CONFIGURACION.
- Centro: código (único por elección), nombre, dirección, departamento y municipio (códigos RENAP, municipio ∈ departamento).
- Mesa: código (único dentro del centro), capacidad > 0.
- Capacidad del centro = suma de sus mesas.
- No eliminar un centro ni cambiar su municipio si deja sin centros a un municipio con candidaturas a alcaldía activas.

## 2.8 Empadronamiento

- Ciudadano autenticado, elección PROGRAMADA y antes del límite de empadronamiento.
- Debe existir en RENAP, estar habilitado y tener ≥ 18 años al inicio de la jornada.
- Un solo empadronamiento por elección.
- Se asigna una mesa **con capacidad disponible del municipio de residencia** (criterio propio, ver ADR-004).
- Sin estados: o se registra con mesa o se responde con el motivo y no se guarda nada.
- Ocupación de mesa + registro en padrón son **atómicos**.
- Se conservan municipio y habilitación verificados para toda la elección.
- Al completar, se envía correo con centro y mesa (sin información de voto).

## 2.9 Voto

- Ciudadano empadronado, elección ABIERTA y antes del cierre.
- **Exactamente una opción por cargo**: candidatura de su papeleta o voto en blanco. Falta un cargo → se rechaza. No existe voto nulo.
- Una sola papeleta por ciudadano/elección; cualquier reintento → **409** "el ciudadano ya votó".
- La papeleta aceptada no se edita ni elimina.
- Participación (quién) y papeleta (qué) en registros separados, sin relación posible.

## 2.10 Escrutinio y resultados

- Al cerrar: se bloquean papeletas nuevas y se consolidan votos por cargo, candidatura y ámbito.
- Porcentajes sobre el total de papeletas aceptadas del ámbito (incluye blancos), **2 decimales**.
- Presidencia: nacional, departamental y municipal. Alcaldía: municipal.
- Estado de publicación: `SIN_PUBLICAR` → `PRELIMINAR` → `DEFINITIVO` (este último lleva la elección a PUBLICADA).
- Preliminar y definitivo son **el mismo conteo**; solo cambia el estado.
- Definitivos: un solo endpoint con `Accept: application/json` o `application/pdf`.

## 2.11 Visibilidad de información

| Información | Quién la ve |
|---|---|
| Partidos y candidaturas aprobados, participación, resultados publicados | Cualquiera, sin autenticar |
| Partidos/candidaturas en cualquier estado + documentos + historial | Representante (solo los propios), revisores y admin |
| Empadronamiento y papeleta de un ciudadano | El propio ciudadano |
| Datos individuales del padrón y reportes de ocupación | Admin |
