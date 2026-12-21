# Control de requerimientos — Proyecto 1 (Software Avanzado)

Fuente: `docs/enunciado_proyecto_1_software_avanzado.md`
Última revisión: 2026-12-22 · Entrega: **21/12/2026 18:00**

Leyenda: ✅ hecho · ⚠️ parcial / por verificar · ❌ falta · ⏸️ pendiente por decisión

> Estado verificado con `./mvnw verify`: **122 pruebas pasan**, cobertura JaCoCo de líneas
> **92 %** en handlers y dominio (mínimo exigido 50 %). Colecciones `.http` ejecutadas contra
> RENAP real en esta revisión.

---

## Pendientes

| # | Pendiente | Sección | Estado |
|---|-----------|---------|--------|
| 1 | Imagen versionada `gerardotax/tse-backend:1.0.0` (+`latest`); arranque desde ella verificado con `APP_IMAGE` en Compose | §12, §13 | ✅ |
| 2 | Evidencia: capturas de correos (Mailpit), archivos en MinIO y registro de notificaciones (`GET /notifications`) | §13 | ❌ manual, se toma en la demo |
| 3 | Reporte JaCoCo versionado en `GT/docs/jacoco/index.html` (lógica de negocio 91,9 %, total 64,4 % de líneas) | §13 | ✅ |
| 4 | Colecciones ejecutadas contra RENAP real el 20/12/2026: `electoral-flow-integrated.http` 46/46 OK; `electoral-flow.http` 83/83 OK (22/12/2026: 87/87) con perfil `prod` y base vacía | §13 | ✅ |
| 5 | Cambios con commit y publicados en `main` (incluye el manual técnico en `GT/docs/`) | §13 | ✅ |
| 6 | `docs/openapi.yaml` regenerado desde la aplicación (40 rutas, 68 esquemas); Swagger UI en `/api/v1/swagger-ui.html` | §12 | ✅ |

## Cerrado en esta revisión

| Requisito | Qué se hizo |
|-----------|-------------|
| §3 modificar/eliminar centros y mesas | `PUT/DELETE /centers/{id}`, `PUT/DELETE /tables/{id}`; solo en `CONFIGURACION`; no deja sin centros un municipio con candidaturas a alcaldía activas (`MunicipalityCoveragePolicy`) |
| §3 consultar mesas disponibles y ocupación | `GET /elections/{id}/centers` (capacidad = suma de mesas) y `GET /elections/{id}/occupancy?onlyAvailable=true` |
| §3/§7 códigos territoriales de RENAP | Centro valida departamento y municipio contra catálogos RENAP (`RenapTerritoryCatalog`, caché en esquema `renap` con vigencia `renap.catalog.ttl-hours`, upsert por código) |
| §4/§5 corregir y reenviar | `PUT /parties/{id}` y `PUT /candidacies/{id}`: solo desde `OBSERVADO`, dentro del plazo, revalida todas las reglas y registra `OBSERVADO → PENDIENTE` en el historial |
| §1 visibilidad del representante | `GET /parties/{id}`, `GET /candidacies/{id}` con historial para el representante (solo lo propio); antes solo revisor/admin |
| §1 visibilidad de candidaturas | `GET /candidacies` ya no lo puede ver cualquier usuario autenticado: el ciudadano solo ve las de su partido |
| §7 importar catálogos RENAP | `SyncTerritoryCatalogsHandler`: descarga `GET /departments` y `GET /municipalities` y los guarda con upsert por código en `renap.department` / `renap.municipality` (una transacción; si RENAP falla no se escribe nada). Se ejecuta al arrancar (`renap.catalog.sync-on-startup`) y con `POST /territories/sync`. Verificado contra RENAP real: 22 departamentos y 340 municipios, sin duplicados al repetir |
| §11 listado de partidos por estado | `GET /parties?electionId&status` |
| §11 empadronados y ocupación | `GET /elections/{id}/occupancy?level=DEPARTAMENTO\|MUNICIPIO\|CENTRO\|MESA` (admin) |
| §11 paginación | `page`/`size` en `/parties`, `/candidacies`, `/occupancy` |
| §6 municipio de residencia | **Corrección**: el empadronamiento usaba el municipio enviado por el cliente; ahora usa el que devuelve RENAP |
| §12 pruebas de API | `ApiSecurityAndValidationTest` (MockMvc): 401, token inválido, 403 por rol, 400 de validación, 404 en Problem Details |
| §12 pruebas reproducibles | `./mvnw verify` usa el perfil `dev` en pruebas; ya no falla por falta de `MAIL_HOST` |
| §13 manual técnico versionable | Movido de `docs (copia 1)/` a `GT/docs/` (contenido idéntico al de git); rutas del README actualizadas |

---

## Flujo y matriz de estados

- ✅ Estados `CONFIGURACION → PROGRAMADA → ABIERTA → CERRADA → PUBLICADA`
- ✅ Solo el administrador ejecuta transiciones
- ✅ Condiciones para programar (presidencial aprobada, alcaldía por municipio con centros, centros con mesas)
- ✅ Centros, mesas y solicitudes rechazan cambios fuera de `CONFIGURACION` (probado)

## 1. Usuarios y permisos

- ✅ Autorregistro con CUI validado en RENAP, una cuenta por CUI, login con CUI + contraseña (JWT)
- ✅ Admin y revisores precargados por configuración; datos demo solo en el perfil demo
- ✅ Representante = ciudadano que registra el partido
- ✅ Consulta pública anónima (`/public/...`)
- ✅ El representante consulta sus partidos y candidaturas con documentos e historial
- ✅ El ciudadano consulta su empadronamiento y su papeleta
- ✅ Padrón individual y reportes de ocupación solo para el administrador

## 2. Calendario y gestión de elecciones

- ✅ Crear elección, modificar fechas en `CONFIGURACION`, consultar
- ✅ Código único (validación + `UNIQUE` en BD)
- ✅ Orden de plazos validado en el dominio (`Election`)
- ✅ Una sola elección no `PUBLICADA` (índice `uq_single_active_election`)
- ✅ Zona `America/Guatemala` para la mayoría de edad

## 3. Centros y mesas

- ✅ Crear, modificar, eliminar y listar centros
- ✅ Crear, modificar y eliminar mesas; código único dentro del centro; capacidad > 0
- ✅ Regla de municipios con candidaturas a alcaldía activas
- ✅ Departamento/municipio validados contra RENAP
- ✅ Mesas disponibles y ocupación
- ✅ Capacidad no excedida ante concurrencia (`PESSIMISTIC_WRITE`, prueba de integración)

## 4. Partidos políticos

- ✅ Registro con logo, documento, teléfono, unicidad sin mayúsculas ni espacios (BD + prueba)
- ✅ Revisión con motivo obligatorio al observar/rechazar; estados finales
- ✅ Historial de revisiones (incluye el reenvío del representante)
- ✅ Notificación al representante
- ✅ Corregir y reenviar desde `OBSERVADO`
- ✅ Un representante = un partido activo por elección

## 5. Candidaturas

- ✅ Registro y revisión con historial y notificación
- ✅ RENAP: habilitado y ≥ 18 años al inicio de la jornada; candidato ≠ representante
- ✅ Máx. una presidencial activa por partido y una alcaldía por municipio; sin otra candidatura activa
- ✅ Corregir y reenviar desde `OBSERVADO` (las reglas de unicidad excluyen la propia solicitud)

## 6. Empadronamiento

- ✅ Solo en `PROGRAMADA` dentro del plazo; una vez por elección
- ✅ RENAP + edad + **municipio de residencia de RENAP**
- ✅ Ocupación de mesa y padrón en la misma transacción
- ✅ Correo con centro y mesa

## 7. Integración RENAP

- ✅ Adapter propio con token cacheado, timeouts configurables, Problem Details
- ✅ Catálogos territoriales importados de RENAP (al arrancar y bajo demanda) con estrategia híbrida (ADR-005)
- ✅ Fallo controlado con CUI reservados verificado: 9999999990001 → 503, 9999999990002 → 502, 9999999990003 → 502 a los 10 s (timeout configurable), siempre Problem Details y sin crear la cuenta

## 8. Voto simulado

- ✅ Papeleta (presidencia + alcaldía del municipio), una opción por cargo o blanco
- ✅ Una papeleta por ciudadano bajo concurrencia, `409` al repetir (prueba de integración)
- ✅ Participación separada de la papeleta; el módulo `voting` no escribe logs con el ciudadano

## 9. Participación

- ✅ Nacional, departamental y municipal, sin autenticación

## 10. Escrutinio y publicación

- ✅ Escrutinio automático al cerrar; `SIN_PUBLICAR → PRELIMINAR → DEFINITIVO`
- ✅ Definitivos en JSON o PDF en el mismo endpoint

## 11. Consultas especiales

- ✅ Partidos y candidaturas filtrados por estado, cargo y municipio, con paginación
- ✅ Empadronados y ocupación por departamento, municipio, centro y mesa (admin), con paginación

## Integraciones externas

- ✅ Correo con Mailpit + registro `PENDIENTE/ENVIADA/FALLIDA`; un fallo no revierte el trámite
- ✅ Archivos en MinIO, solo metadatos en BD, validación de tipo/tamaño, descarga autorizada
- ✅ Configuración externa por ambiente

## 12. Requisitos técnicos

- ✅ Java 25, Spring Boot 4.2, Maven Wrapper, Swagger UI
- ✅ Monolito modular con API pública por módulo y grafo acíclico (ArchUnit)
- ✅ PostgreSQL + Flyway por módulo; Bean Validation + Problem Details; Spring Security + JWT + BCrypt
- ✅ Unitarias (92 % en handlers y dominio), API (MockMvc), integración (Testcontainers: capacidad, papeleta única, unicidad)
- ✅ Dockerfile y Compose con redes y volúmenes
- ✅ Imagen en Docker Hub: `gerardotax/tse-backend:1.0.0`

## 13. Entrega

- ✅ Código, Maven Wrapper, README, `.env.example`, migraciones, pruebas, Dockerfile, Compose
- ✅ Manual técnico en `GT/docs/` (arquitectura, C4, modelo de datos, ADR, RENAP, privacidad del voto)
- ✅ Colección `.http` por flujo con casos negativos; el README indica herramienta y orden
- ✅ Datos demo: 3 partidos aprobados, 2 departamentos, 3 municipios, 6 centros, 12 mesas, 50 cuentas, 50 empadronados, 30 papeletas, solicitudes pendientes/observadas/rechazadas
- ✅ Reporte JaCoCo: `GT/docs/jacoco/index.html`
- ❌ Capturas de evidencia
- ✅ Imagen en Docker Hub: `gerardotax/tse-backend:1.0.0`
