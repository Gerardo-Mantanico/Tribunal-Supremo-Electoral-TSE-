# 05 · Casos de uso

Cada caso de uso es un **slice vertical** (VSA) dentro de `usecases/<capacidad>/<caso>`: contiene `Command` o `Query`, `UseCase` y `Result` en `core`, más `Endpoint`, `Request` y `Response` en `http` cuando expone HTTP. Los nombres de capacidad de la tabla son internos; `files` y `notifications` se implementan en `platform`.
Formato: Actor · Precondiciones · Flujo principal · Errores/alternos · Postcondiciones · RF relacionados.

## Índice

| UC | Nombre | Módulo (capacidad interna) | Actor |
|---|---|---|---|
| UC-01 | Registrar cuenta de ciudadano | electorado (identity) | Ciudadano |
| UC-02 | Iniciar sesión | electorado (identity) | Todos |
| UC-03 | Precargar admin y revisores | electorado (identity) | Sistema |
| UC-04 | Crear elección | gestion-electoral (elections) | Admin |
| UC-05 | Modificar fechas de elección | gestion-electoral (elections) | Admin |
| UC-06 | Programar elección | gestion-electoral (elections) | Admin |
| UC-07 | Abrir elección | gestion-electoral (elections) | Admin |
| UC-08 | Cerrar elección y escrutar | gestion-electoral + results | Admin / Sistema |
| UC-09 | Publicar resultados preliminares | results | Admin |
| UC-10 | Publicar resultados definitivos | results + gestion-electoral (elections) | Admin |
| UC-11 | Gestionar centros | gestion-electoral (venues) | Admin |
| UC-12 | Gestionar mesas | gestion-electoral (venues) | Admin |
| UC-13 | Consultar ocupación | electorado (registration) | Admin |
| UC-14 | Registrar partido | gestion-electoral (parties) | Ciudadano → Representante |
| UC-15 | Corregir y reenviar partido | gestion-electoral (parties) | Representante |
| UC-16 | Registrar candidatura | gestion-electoral (candidacies) | Representante |
| UC-17 | Corregir y reenviar candidatura | gestion-electoral (candidacies) | Representante |
| UC-18 | Revisar solicitud (aprobar/observar/rechazar) | gestion-electoral (review) | Revisor |
| UC-19 | Consultar historial de revisiones | gestion-electoral (parties/candidacies) | Representante, revisor, admin |
| UC-20 | Consultar partidos y candidaturas | gestion-electoral (parties/candidacies) | Público / roles |
| UC-21 | Empadronarse | electorado (registration) | Ciudadano |
| UC-22 | Consultar mi empadronamiento | electorado (registration) | Ciudadano |
| UC-23 | Consultar mi papeleta | voting | Ciudadano |
| UC-24 | Emitir voto | voting | Ciudadano |
| UC-25 | Consultar participación | results | Público |
| UC-26 | Consultar resultados (prelim./definit./PDF) | results | Público |
| UC-27 | Subir y descargar archivos | platform.files (adaptador) | Representante / roles |
| UC-28 | Enviar y registrar notificación | platform.notifications (adaptador) | Sistema |
| UC-29 | Consultar padrón y reportes | electorado (registration) | Admin |

---

## UC-01 Registrar cuenta de ciudadano
- **Actor:** Ciudadano (anónimo). **Precond.:** ninguna.
- **Flujo:** (1) envía CUI, correo, contraseña → (2) valida formato (Bean Validation) → (3) verifica que no exista cuenta con ese CUI o correo → (4) consulta RENAP vía puerto `CitizenRegistry` → (5) comprueba `habilitado = true` y edad mínima de 18 años → (6) guarda cuenta con hash → (7) responde 201.
- **Errores:** 400 validación · 409 CUI ya con cuenta · 404/422 CUI no existe o no habilitado · 502/503/504 RENAP falló (Problem Details, nada guardado).
- **Post.:** cuenta con rol CITIZEN. **RF:** 01, 02, 05, 49–51.

## UC-02 Iniciar sesión
- **Flujo:** credenciales → verifica hash → emite JWT con `sub`, `roles`.
- **Errores:** 401 credenciales inválidas. **RF:** 03, 06.

## UC-03 Precargar admin y revisores
- **Flujo:** al arrancar, `ApplicationRunner` lee configuración externa y crea cuentas si no existen (idempotente).
- **RF:** 04.

## UC-04 Crear elección
- **Actor:** Admin. **Precond.:** no existe otra elección no PUBLICADA.
- **Flujo:** código, nombre, 5 fechas → valida orden de plazos → crea en CONFIGURACION con ambos cargos.
- **Errores:** 409 código duplicado o elección activa existente · 422 fechas desordenadas. **RF:** 08, 09, 16.

## UC-05 Modificar fechas
- **Precond.:** estado CONFIGURACION. **Errores:** 409 estado inválido · 422 orden. **RF:** 10.

## UC-06 Programar elección
- **Precond.:** CONFIGURACION; venció límite de candidaturas.
- **Flujo:** valida (a) ≥1 candidatura presidencial aprobada, (b) cada municipio con centros tiene ≥1 candidatura a alcaldía aprobada, (c) ≥1 centro, (d) cada centro ≥1 mesa → marca solicitudes PENDIENTE/OBSERVADO como excluidas → congela papeleta y estructura → estado PROGRAMADA.
- **Errores:** 409/422 con lista de condiciones incumplidas. **RF:** 11, 15.
- **Nota de diseño:** `elections`, `candidacies` y `venues` son capacidades del módulo `gestion`; se coordinan con puertos/servicios internos, no mediante APIs públicas de módulos separados.

## UC-07 Abrir elección
- **Precond.:** PROGRAMADA y `ahora >= inicio`. **Errores:** 409. **RF:** 12.

## UC-08 Cerrar elección y escrutar
- **Precond.:** ABIERTA y `ahora >= cierre`.
- **Flujo:** la capacidad `elections` de `gestion` cambia a CERRADA y publica `ElectionClosed`; el módulo `results` ejecuta el escrutinio **en la misma transacción local de la aplicación** (se prefiere atomicidad: o cierra y escruta o nada) → resultados en SIN_PUBLICAR.
- **RF:** 13, 63, 65–67.

## UC-09 Publicar preliminares
- **Precond.:** CERRADA, resultados SIN_PUBLICAR. **Post.:** PRELIMINAR. **RF:** 64, 69.

## UC-10 Publicar definitivos
- **Precond.:** CERRADA, resultados PRELIMINAR. **Post.:** DEFINITIVO y elección PUBLICADA (misma transacción). **RF:** 14, 64, 68.

## UC-11 / UC-12 Gestionar centros y mesas
- **Precond.:** CONFIGURACION. Validar códigos contra catálogo RENAP; capacidad > 0; respetar RF-21.
- **Errores:** 409 duplicado o estado inválido · 422 regla de alcaldía. **RF:** 18–21.

## UC-13 Consultar ocupación
- Admin; filtros por depto/municipio/centro/mesa; paginado. **RF:** 22, 71.

## UC-14 Registrar partido
- **Actor:** Ciudadano autenticado. **Precond.:** elección CONFIGURACION y dentro del plazo.
- **Flujo:** valida campos y archivos (tipo/tamaño) → verifica unicidad nombre/siglas (normalizados) → verifica que el ciudadano no represente otro partido activo → sube logo y PDF al servicio de archivos → crea partido PENDIENTE con historial inicial.
- **Errores:** 409 duplicados o ya representa otro partido · 413/415 archivo inválido · 422 fuera de plazo. **RF:** 24–27, 78–79.
- **Nota:** respaldar con **restricciones únicas en BD** (índice único sobre `lower(trim(nombre))` parcial donde estado ≠ RECHAZADO).

## UC-15 Corregir y reenviar partido
- **Precond.:** OBSERVADO, dentro del plazo, el actor es el representante.
- **Flujo:** modifica campos no automáticos (excepto elección) → revalida todo → PENDIENTE + historial. **RF:** 28.

## UC-16 Registrar candidatura
- **Precond.:** partido del representante APROBADO; CONFIGURACION; dentro del plazo.
- **Flujo:** valida cargo/municipio → consulta RENAP (existe, habilitado, edad ≥18 al inicio) → candidato ≠ representante → sin otra candidatura activa → límites por partido → sube foto y documento → PENDIENTE.
- **Errores:** 409 duplicidad · 422 reglas · 502/504 RENAP. **RF:** 30–35.

## UC-17 Corregir y reenviar candidatura — análogo a UC-15. **RF:** 36.

## UC-18 Revisar solicitud
- **Actor:** Revisor. **Precond.:** solicitud PENDIENTE y elección CONFIGURACION.
- **Flujo:** decisión (APROBAR | OBSERVAR+motivo | RECHAZAR+motivo) → cambia estado → agrega entrada al historial → publica evento `ReviewCompleted` → (post-commit) notifica por correo.
- **Errores:** 422 sin motivo · 409 estado no PENDIENTE. **RF:** 37–40.

## UC-19 Consultar historial — **RF:** 39.

## UC-20 Consultar partidos y candidaturas
- Público: solo aprobados. Representante: solo los propios (cualquier estado). Revisor/admin: todos. Filtros: estado, cargo, municipio. **RF:** 70, 72.

## UC-21 Empadronarse
- **Actor:** Ciudadano. **Precond.:** PROGRAMADA y antes del límite; sin empadronamiento previo.
- **Flujo:** (1) consulta RENAP → (2) valida habilitado y edad → (3) **transacción**: reservar puesto en mesa del municipio (`UPDATE ... WHERE ocupados < capacidad`) + insertar padrón → (4) commit → (5) evento `VoterRegistered` → notificación.
- **Errores:** 409 ya empadronado · 409/422 sin cupo en el municipio · 422 menor/inhabilitado · 504 RENAP. En todos, nada queda guardado. **RF:** 41–47.

## UC-22 Consultar mi empadronamiento — **RF:** 48.

## UC-23 Consultar mi papeleta
- **Precond.:** empadronado; papeleta congelada. Muestra candidaturas presidenciales + alcaldía de su municipio asignado. **RF:** 54.

## UC-24 Emitir voto
- **Actor:** Ciudadano empadronado. **Precond.:** ABIERTA y `ahora < cierre`.
- **Flujo:** valida una opción por cargo (candidatura de **su** papeleta o BLANCO) → **transacción**: insertar `participacion` (UNIQUE elección+ciudadano) + insertar `papeleta` y `selecciones` (sin ciudadano ni mesa) → commit.
- **Errores:** 409 "ya votó" (violación de UNIQUE o participación existente) · 422 cargo omitido / candidatura ajena · 409 elección no abierta.
- **RF:** 55–60. Ver `10-consistencia-y-privacidad-voto.md`.

## UC-25 Consultar participación
- Público; nacional/depto/municipio; sin resultados por candidatura. **RF:** 61–62.

## UC-26 Consultar resultados
- Preliminares (CERRADA tras publicar) · Definitivos JSON/PDF (PUBLICADA) con negociación de contenido. **RF:** 68–69.

## UC-27 Subir y descargar archivos
- Subida durante UC-14/UC-16. Descarga pública solo de logo/foto aprobados; documentos privados solo para dueño, revisores y admin. **RF:** 78–81.

## UC-28 Enviar y registrar notificación
- **Disparador:** evento de dominio post-commit.
- **Flujo:** crear registro PENDIENTE → enviar vía puerto `MailSender` → ENVIADA o FALLIDA (intentos+1). Un fallo **no** afecta el trámite. **RF:** 73–77.

## UC-29 Consultar padrón y reportes — Admin; paginado. **RF:** 71.
