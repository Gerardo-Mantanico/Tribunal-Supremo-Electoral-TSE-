# 03 · Requerimientos funcionales

Prioridad: **P0** = núcleo evaluable / bloqueante, **P1** = necesario para cumplir el enunciado, **P2** = deseable.
Módulo = uno de los cuatro módulos de negocio responsables (ver `06-modulos-y-limites.md`). La capacidad interna se indica en el encabezado; no constituye un módulo separado. Sección = sección del enunciado.

## Identidad y acceso (`electorado.identity`) — Sección 1

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-01 | Autorregistro de ciudadano con CUI, correo de prueba y contraseña. Solo procede si el CUI existe y está habilitado en RENAP. | 1 | P0 |
| RF-02 | Un CUI solo puede tener una cuenta. | 1 | P0 |
| RF-03 | Inicio de sesión con CUI (ciudadano) o identificador de staff y contraseña; emite JWT Bearer. | 1 | P0 |
| RF-04 | Precarga al arrancar del administrador inicial y revisores desde configuración externa (env vars o BD). | 1 | P0 |
| RF-05 | Contraseñas almacenadas con hash (BCrypt/Argon2). | 12 | P0 |
| RF-06 | Autorización por rol (ADMIN, REVIEWER, CITIZEN) y por recurso (representante solo sobre lo propio; ciudadano solo sobre lo propio). 401 y 403 diferenciados. | 1,12 | P0 |
| RF-07 | El permiso de representante se deriva de haber registrado un partido; no se asigna manualmente. | 1 | P1 |

## Elecciones y calendario (`gestion.elections`) — Sección 2

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-08 | El admin crea una elección con código único, nombre y las cinco fechas, validando el orden de plazos. | 2 | P0 |
| RF-09 | Solo una elección no PUBLICADA a la vez. | 2 | P0 |
| RF-10 | Modificar fechas solo en CONFIGURACION respetando el orden. | 2 | P1 |
| RF-11 | Transición CONFIGURACION → PROGRAMADA validando todas las condiciones; congela papeleta, centros y mesas; deja fuera solicitudes PENDIENTE/OBSERVADO. | 2 | P0 |
| RF-12 | Transición PROGRAMADA → ABIERTA si `ahora >= inicio`. | 2 | P0 |
| RF-13 | Transición ABIERTA → CERRADA si `ahora >= cierre`; dispara escrutinio automático. | 2,10 | P0 |
| RF-14 | Transición CERRADA → PUBLICADA tras publicar preliminares; publica definitivos. | 2,10 | P0 |
| RF-15 | Rechazar transiciones inválidas o que no respeten calendario (con motivo). | 2 | P0 |
| RF-16 | Toda hora se interpreta en America/Guatemala (UTC−6). Uso de un `Clock` inyectable. | 2 | P1 |
| RF-17 | Consultar elecciones y su estado (admin; resumen público). | 2 | P1 |

## Centros y mesas (`gestion.venues`) — Sección 3

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-18 | CRUD de centros (código único por elección, nombre, dirección, depto, municipio válidos en catálogo RENAP) solo en CONFIGURACION. | 3 | P0 |
| RF-19 | CRUD de mesas (código único por centro, capacidad > 0) solo en CONFIGURACION. | 3 | P0 |
| RF-20 | Capacidad del centro = suma de mesas. | 3 | P1 |
| RF-21 | Impedir eliminar un centro o cambiar su municipio si deja a un municipio con candidaturas a alcaldía activas sin centros. | 3 | P1 |
| RF-22 | Consultar mesas disponibles y ocupación. | 3,11 | P1 |
| RF-23 | Asignar un puesto en una mesa del municipio sin exceder capacidad, incluso con concurrencia. | 3,6 | P0 |

## Partidos (`gestion.parties`) — Sección 4

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-24 | Ciudadano autenticado registra un partido (nombre ≤100, siglas ≤10, teléfono 8 dígitos, logotipo, documentación PDF) en CONFIGURACION y antes del límite. | 4 | P0 |
| RF-25 | Unicidad de nombre y siglas entre partidos activos de la elección (case-insensitive, trim). | 4 | P0 |
| RF-26 | Un ciudadano no representa más de un partido activo por elección. | 4 | P0 |
| RF-27 | Estado inicial PENDIENTE. | 4 | P0 |
| RF-28 | Representante edita y reenvía un partido OBSERVADO dentro del plazo; se revalidan todas las reglas; no se cambia la elección. | 4 | P1 |
| RF-29 | Logotipo público tras aprobación; documentación privada. | 4 | P1 |

## Candidaturas (`gestion.candidacies`) — Sección 5

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-30 | Solo partidos APROBADOS registran candidaturas, en CONFIGURACION y antes del límite. | 5 | P0 |
| RF-31 | Validar candidato en RENAP: existe, habilitado, ≥18 años al inicio de jornada. | 5 | P0 |
| RF-32 | El candidato no puede ser el representante del partido que lo postula ni tener otra candidatura activa en la elección. | 5 | P0 |
| RF-33 | Cargo PRESIDENCIA (sin municipio) o ALCALDIA (municipio con ≥1 centro en la elección). | 5 | P0 |
| RF-34 | Máx. 1 candidatura activa a PRESIDENCIA por partido y 1 a ALCALDIA por partido y municipio. | 5 | P0 |
| RF-35 | Fotografía PNG/JPEG ≤2 MB (pública al aprobar) y documento legal PDF ≤5 MB (privado). | 5 | P1 |
| RF-36 | Edición/reenvío de candidatura OBSERVADA con revalidación completa. | 5 | P1 |

## Revisión compartida (`gestion.review`, subcomponente de partidos y candidaturas) — Sección 4

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-37 | Revisor aprueba, observa o rechaza una solicitud PENDIENTE (observar/rechazar exige motivo). | 4 | P0 |
| RF-38 | APROBADO y RECHAZADO son estados finales; sin transiciones automáticas por vencimiento. | 4 | P0 |
| RF-39 | Historial de revisiones (estado previo/nuevo, motivo, fecha, usuario) consultable junto al estado actual. | 4 | P0 |
| RF-40 | Notificar por correo el resultado de cada revisión al representante. | 4 | P0 |

## Empadronamiento (`electorado.registration`) — Secciones 6 y 7

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-41 | Ciudadano solicita empadronamiento con elección PROGRAMADA y antes del límite. | 6 | P0 |
| RF-42 | Verificar en RENAP existencia, habilitación y ≥18 años al inicio de jornada. | 6 | P0 |
| RF-43 | Un solo empadronamiento por elección y ciudadano. | 6 | P0 |
| RF-44 | Asignar mesa disponible del municipio de residencia con criterio propio. | 6 | P0 |
| RF-45 | Ocupar puesto y registrar en el padrón en **una sola transacción**; ante fallo no se guarda nada y se responde con motivo. | 6 | P0 |
| RF-46 | Conservar municipio y habilitación verificados para toda la elección. | 6 | P1 |
| RF-47 | Enviar correo con centro y mesa asignados (sin datos de voto). | 6 | P0 |
| RF-48 | El ciudadano consulta su propio empadronamiento y mesa. | 1,6 | P1 |

## Integración RENAP (`electorado.renap`) — Sección 7

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-49 | Cliente REST autenticado hacia RENAP: consulta individual por CUI, listado paginado con filtros, catálogos de departamentos y municipios. | 7 | P0 |
| RF-50 | Manejo de errores Problem Details, timeouts configurables y fallos aleatorios; CUI reservados dan fallos deterministas. | 7,11 | P0 |
| RF-51 | Ante fallo/demora de RENAP responder Problem Details dentro del tiempo máximo y **sin registrar operaciones incompletas**. | 11 | P0 |
| RF-52 | Estrategia documentada (bajo demanda / sincronización / híbrida) sobre duplicados, vigencia, errores y datos personales. | 7 | P0 |
| RF-53 | Los códigos de depto/municipio del sistema deben corresponder al catálogo RENAP. | 7 | P0 |

## Votación (`voting`) — Sección 8

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-54 | Ciudadano empadronado consulta su papeleta (presidencia + alcaldía de su municipio asignado). | 8 | P0 |
| RF-55 | Emitir voto: exactamente una opción por cargo (candidatura de la papeleta o blanco); se rechaza si omite un cargo; sin voto nulo. | 8 | P0 |
| RF-56 | Solo con elección ABIERTA y antes del cierre. | 8 | P0 |
| RF-57 | Una sola papeleta por ciudadano; todo envío posterior → 409 "ya votó". | 8 | P0 |
| RF-58 | Participación y aceptación de papeleta se confirman atómicamente, incluso con concurrencia. | 8 | P0 |
| RF-59 | Participación (elección, ciudadano, mesa) separada de papeleta emitida (id aleatorio, elección, municipio, selecciones). Ningún dato (tabla, evento, log, reporte, correo) enlaza ciudadano con selecciones. | 8 | P0 |
| RF-60 | Papeleta aceptada inmutable (no editable ni eliminable). | 8 | P0 |

## Resultados (`results`) — Secciones 9, 10, 11

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-61 | Consulta pública anónima de participación: empadronados, papeletas aceptadas, % participación y % abstención, nacional/departamental/municipal, desde ABIERTA. | 9 | P0 |
| RF-62 | No publicar preferencias ni resultados por candidatura antes de publicar preliminares. | 9 | P0 |
| RF-63 | Escrutinio automático al cerrar: consolida por cargo, candidatura y ámbito. | 10 | P0 |
| RF-64 | Admin publica resultados preliminares (CERRADA) y luego definitivos (→ PUBLICADA); mismo conteo, cambia estado de publicación. | 10 | P0 |
| RF-65 | Porcentajes sobre papeletas aceptadas del ámbito (incluye blanco), 2 decimales. | 10 | P0 |
| RF-66 | Presidencia: nacional, departamental, municipal. Alcaldía: municipal. | 10 | P0 |
| RF-67 | Estado de publicación SIN_PUBLICAR / PRELIMINAR / DEFINITIVO. | 10 | P0 |
| RF-68 | Un endpoint de resultados definitivos que responde JSON o PDF según `Accept`. | 10 | P0 |
| RF-69 | Consulta pública de resultados preliminares (solo en CERRADA tras publicarse). | 2,10 | P1 |

## Consultas especiales — Sección 11

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-70 | Listado de partidos y candidaturas filtrado por estado, cargo y municipio, con paginación (visibilidad según rol). | 11 | P1 |
| RF-71 | Empadronados y ocupación por departamento, municipio, centro y mesa con capacidad disponible (solo admin). | 11 | P1 |
| RF-72 | Consulta pública de partidos y candidaturas aprobados (sin autenticación). | 1 | P1 |

## Notificaciones (`platform.notifications`) — Integraciones, soporte técnico

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-73 | Enviar correos (vía servicio externo) al observar/aprobar/rechazar y al confirmar empadronamiento; indicar trámite, estado y motivo. | Integ. | P0 |
| RF-74 | Registrar cada notificación: destinatario, trámite, estado (PENDIENTE/ENVIADA/FALLIDA), intentos, fecha. | Integ. | P0 |
| RF-75 | Un fallo de envío no revierte trámites confirmados. | Integ. | P0 |
| RF-76 | Los correos enviados se pueden verificar en la demo. | Integ. | P0 |
| RF-77 | Reintentos de envío (opcional). | Integ. | P2 |

## Archivos (`platform.files`) — Integraciones, soporte técnico

| ID | Requerimiento | Sec. | Prior. |
|---|---|---|---|
| RF-78 | Logotipos, fotos y documentos en un servicio externo; en BD solo referencias y metadatos. | Integ. | P0 |
| RF-79 | Validar tamaño, tipo (PNG/JPEG o PDF) y autorización de acceso. | Integ. | P0 |
| RF-80 | Documentos privados nunca públicos; descarga solo para representante dueño, revisores y admin. | Integ. | P0 |
| RF-81 | Demostrar carga, consulta y descarga autorizada. | Integ. | P1 |

## Datos de demostración

| ID | Requerimiento | Prior. |
|---|---|---|
| RF-82 | Migraciones Flyway exclusivas del perfil `demo` con los datos mínimos (ver `14-entregables-checklist.md`), incluyendo solicitudes pendientes, observadas y rechazadas. | P1 |

**Total: 82 RF** (P0 ≈ 55).
