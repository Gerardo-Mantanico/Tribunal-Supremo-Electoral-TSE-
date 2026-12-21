# 14 · Entregables y checklist

**Fecha límite:** 21-dic-2026, 18:00 · **Individual**

## Repositorio Git
- [ ] Código fuente + Maven Wrapper (`mvnw`, `.mvn/`)
- [ ] `README.md` (requisitos, arranque, perfiles, herramienta de colección y orden de ejecución, credenciales demo ficticias)
- [ ] Configuración de ejemplo **sin secretos** (`.env.example`, `application-*.yml` sin claves)
- [ ] Migraciones Flyway por esquema interno/capacidad, agrupadas bajo uno de los cuatro módulos + datos `demo` exclusivos del perfil
- [ ] Pruebas (unitarias, API, integración, arquitectura)
- [ ] `Dockerfile` y `docker-compose.yml`
- [ ] Reporte de cobertura JaCoCo (≥ 50 % de líneas de lógica de negocio)
- [ ] Verificar que **no hay secretos** en el historial (`git log -p | grep -i key`)

## Imagen Docker Hub
- [ ] Imagen etiquetada (`usuario/electoral-backend:1.0.0`)
- [ ] Arranque demostrado desde la imagen publicada (compose que la use)

## Manual técnico
- [ ] Diagrama de arquitectura (los cuatro módulos de negocio y sus dependencias; soporte técnico diferenciado)
- [ ] C4 nivel 1 (contexto) y nivel 2 (contenedores); diagramas adicionales si procede (estados, secuencia de voto)
- [ ] Diagrama de tablas (modelo físico: tablas, columnas, claves, restricciones)
- [ ] ADR de límites (`adr/ADR-001`)
- [ ] ADR de selección de servicios externos (correo, archivos; ≥2 alternativas cada uno)
- [ ] Estrategia de integración con RENAP (estrategia, duplicados, vigencia, errores, datos personales)
- [ ] Modelo de consistencia y privacidad del voto

## Evidencia de funcionamiento
- [ ] Colección de peticiones ejecutable (`.http`, Yaak o Postman) **por flujo**, con variables de entorno sin secretos **y casos negativos**
- [ ] Capturas de notificaciones recibidas (Mailpit)
- [ ] Capturas de archivos en el almacenamiento (MinIO)
- [ ] Registro de notificaciones con su estado (tabla o endpoint)
- [ ] Demostración de fallo de integración controlado (CUI reservado de RENAP → Problem Details en tiempo configurable, sin datos parciales)
- [ ] Demostración de carga, consulta y descarga autorizada de archivos (incluyendo rechazo a documento privado sin permiso)

## Datos ficticios mínimos (perfil `demo`)

| Dato | Cantidad |
|---|---|
| Partidos aprobados | 3 |
| Departamentos con centros | 2 |
| Municipios con centros | 3 |
| Centros | 6 |
| Mesas | 12 |
| Cuentas de ciudadanos registradas | 50 |
| Empadronados | 50 |
| Papeletas aceptadas | 30 |
| Solicitudes **pendientes, observadas y rechazadas** | incluir al menos 1 de cada tipo (partidos y candidaturas) |

> Cuidar la coherencia: las 50 cuentas deben usar CUI **existentes y habilitados** en el RENAP simulado; las mesas (12) deben tener capacidad ≥ la demanda por municipio; las 30 papeletas deben respetar privacidad (UUID aleatorio, sin vínculo).

## Verificación final (smoke test el día de entrega)
1. `git clone` limpio → `docker compose up` → app arriba.
2. Swagger UI accesible.
3. Login admin → crear elección → … → publicar definitivos → descargar PDF.
4. 401 sin token, 403 con rol incorrecto.
5. Un correo llega a Mailpit en cada revisión y empadronamiento.
6. `./mvnw verify` verde con JaCoCo ≥ 50 %.

---

*Luis Gerardo Marcelino Tax Mantanico — Carnet 201930539*
