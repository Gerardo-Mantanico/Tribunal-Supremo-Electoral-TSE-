# 13 · Plan de implementación

**Hoy:** martes 15-dic-2026. **Entrega:** lunes 21-dic-2026, 18:00. Quedan ~6 días: se prioriza un **esqueleto ejecutable end-to-end** y luego se profundiza.

## 13.1 Principios
1. **Vertical primero:** un flujo completo (registro → login → elección) antes que todos los módulos a medias.
2. **Infraestructura temprano:** Docker Compose, Flyway y CI local desde el día 1 (son entregables y evitan sorpresas).
3. **P0 antes que P1/P2** (ver prioridades en `03`).
4. **Lo evaluable primero:** concurrencia, privacidad, integraciones reales, Problem Details, 401/403.
5. **Congelar el alcance el día 5**; el día 6 es solo documentación, evidencia y publicación.

## 13.2 Cronograma

### Día 1 — mar 15 / mié 16 · Cimientos + identidad + RENAP
- [ ] Repositorio Git, `pom.xml`, Maven Wrapper, estructura de paquetes, `.gitignore`, `.env.example`.
- [ ] `docker-compose.yml` (postgres, mailpit, minio) + perfiles `dev`/`demo`.
- [ ] Crear los cuatro módulos (`gestion`, `electorado`, `voting`, `results`) y configurar Flyway por esquema interno; `platform.shared` (Clock, Problem Details, paginación).
- [ ] En `electorado.identity`: Spring Security + JWT, registro, login y precarga admin/revisores.
- [ ] En `electorado.renap`: puerto + `RestClient` adapter, timeouts configurables, mapeo de errores y sincronización de catálogos.
- [ ] Swagger UI funcionando.
- **Hito:** `POST /auth/register` valida contra RENAP real y `login` devuelve JWT. ArchUnit base corriendo.

### Día 2 — jue 17 · Elecciones + centros/mesas
- [ ] En `gestion.elections`: crear, modificar fechas y máquina de estados.
- [ ] Índice único de elección activa, `CHECK` de fechas.
- [ ] En `gestion.venues`: CRUD centros/mesas con validación de catálogo y reglas de estado; consulta de disponibilidad.
- [ ] Pruebas unitarias del dominio `Election` (todas las transiciones).
- **Hito:** admin crea elección, centros y mesas por API.

### Día 3 — vie 18 · Archivos + notificaciones + partidos + candidaturas + revisión
- [ ] En `platform.files`: MinIO adapter, validación por magic bytes y descarga autorizada.
- [ ] En `platform.notifications`: SMTP→Mailpit, bitácora de estados y listener post-commit.
- [ ] En `gestion`: `review` compartido + `parties` (registro, corrección, unicidad con índices parciales).
- [ ] En `gestion.candidacies`: validación RENAP, reglas, límites, revisión e historial.
- [ ] Prueba de integración #3 (unicidad de partido).
- **Hito:** flujo registrar → observar → corregir → aprobar con correo visible en Mailpit.

### Día 4 — sáb 19 · Programar + empadronamiento + voto
- [ ] En `gestion`: validar precondiciones (candidaturas y centros) y congelar papeleta/estructura.
- [ ] En `electorado.registration`: asignación atómica de mesa, padrón y correo.
- [ ] Prueba de integración #1 (capacidad concurrente).
- [ ] En `voting`: papeleta, voto, participación separada y 409 por duplicado.
- [ ] Prueba de integración #2 (una papeleta concurrente).
- **Hito:** flujo completo hasta votar con verificación de privacidad.

### Día 5 — dom 20 · Resultados + calidad
- [ ] En `results`: escrutinio al cerrar, publicar preliminar/definitivo, participación pública y endpoint JSON/PDF (OpenPDF).
- [ ] Migraciones `demo` (datos mínimos de `14`) y verificación con una ejecución completa.
- [ ] Pruebas API (MockMvc, 401/403) y completar unitarias hasta superar 50 % (JaCoCo).
- [ ] Dockerfile multi-stage + compose completo; probar `docker compose up` desde cero.
- **Hito:** **congelamiento de funcionalidad**.

### Día 6 — lun 21 (hasta 18:00) · Entrega
- [ ] Publicar imagen en Docker Hub (`:1.0.0`) y probar arranque desde ella.
- [ ] Colección de peticiones (`.http`/Yaak/Postman) por flujo con casos negativos.
- [ ] Capturas: correos en Mailpit, archivos en MinIO, tabla `notification`, fallo controlado con CUI reservado.
- [ ] Manual técnico: C4 (contexto y contenedores), diagrama de arquitectura, diagrama de tablas, ADR, estrategia RENAP, modelo de consistencia/privacidad.
- [ ] README (arranque, herramienta de colección y orden de ejecución, perfiles).
- [ ] Reporte JaCoCo en el repo. Revisión final contra `14-entregables-checklist.md`.
- **Meta:** **todo listo a las 15:00**; 3 horas de margen.

## 13.3 Orden de construcción de cada slice (rutina)
1. Escribir test de dominio/UseCase (rojo) → 2. dominio → 3. Command/Query y UseCase → 4. endpoint + request/response → 5. adaptador/migración → 6. test API → 7. entrada en colección de peticiones.

## 13.4 Si el tiempo aprieta (recorte)
| Recortar primero | Mantener siempre |
|---|---|
| Reintentos de correo (P2) | Integraciones reales (RENAP, correo, archivos) |
| Caché de ciudadanos RENAP | Las 3 pruebas de integración |
| Circuit breaker | Privacidad del voto y 409 |
| Consultas especiales avanzadas (RF-70/71 filtros extra) | Máquina de estados y matriz operación × estado |
| Separar `review` como módulo (mantenerlo como capacidad interna `gestion.review`) | Problem Details + 401/403 |
| Entidades de dominio separadas de JPA en módulos CRUD | Docker Hub + datos demo mínimos |
| Resultados departamentales presidenciales detallados (dejar al final) | Resultados definitivos JSON/PDF |

## 13.5 Riesgos y mitigación
| Riesgo | Mitigación |
|---|---|
| RENAP con fallos/demoras aleatorios durante desarrollo | Dobles de prueba en tests; reintento acotado; timeout corto en `dev` |
| Spring Boot 4.x / Java 25 con librerías aún sin soporte | Confirmar versiones con el docente el día 1; fijar BOM; plan B Boot 3.5 / Java 21 si el docente lo valida |
| Testcontainers lento o sin Docker en el equipo | Verificar el día 1 que `docker` funciona |
| Datos demo con CUI inexistentes en RENAP | Pedir/usar lista de CUI válidos del RENAP simulado; la semilla puede insertar cuentas sin pasar por RENAP |
| PDF de resultados | Limitar a tabla simple por cargo/ámbito |
| Tiempo | Congelar alcance día 5; usar sección 13.4 |

## 13.6 Ruta futura de reorganización de paquetes por fases

Esta ruta traduce la distribución de `../docs/architecture.md` al sistema
electoral. **No ejecuta ni autoriza por sí sola cambios de código**: cada fase
se inicia cuando el equipo confirme el estado base y revise el resultado de la
fase anterior. La reorganización conserva endpoints, reglas, tablas, esquemas
Flyway y comportamiento; el cambio principal es de paquetes y límites.
Cuando una fase mueve un contrato que todavía usa una fase pendiente, puede
mantenerse una fachada de compatibilidad temporal que delegue al nuevo módulo.
La fachada no duplica reglas ni persistencia y se elimina en la fase de cierre.

| Fase | Alcance | Criterio de salida |
|---|---|---|
| 0. Línea base | Inventariar slices, paquetes, contratos, pruebas, rutas HTTP y migraciones; acordar qué cambios actuales forman parte del baseline. | Compilación y pruebas de referencia registradas; inventario de movimientos aprobado. |
| 1. Esqueleto y límites | Crear/verificar `gestion`, `electorado`, `voting`, `results`, `composition`, `platform` y `configuration`; definir `core/moduleapi`, puertos compartidos y reglas ArchUnit. | Exactamente cuatro módulos; dependencias acíclicas y reglas de importación comprobadas, sin mover aún los casos de uso. |
| 2. `electorado` | Reorganizar `identity`, `renap` y `registration` bajo `domain`, `core`, `usecases/<capacidad>/<caso>/{core,http}` e `infrastructure`; mantener puertos de elección/snapshot definidos en este módulo. | Pruebas de identidad, RENAP, cupos y empadronamiento pasan; sin acceso directo a paquetes internos de `gestion`. |
| 3. `gestion` | Reorganizar `elections`, `venues`, `parties`, `candidacies` y `review`; implementar en adaptadores los puertos de `electorado` y publicar solo los contratos electorales necesarios. | Flujos de programación, centros, revisión y congelamiento pasan; no se introduce ciclo modular. |
| 4. `voting` | Reorganizar consulta de papeleta y emisión del voto; consumir contratos públicos de `gestion` y `electorado`. | Pruebas concurrentes e invariantes de privacidad pasan; no existe vínculo identidad-selecciones. |
| 5. `results` | Reorganizar escrutinio, participación agregada, publicación y consultas; consumir solo contratos públicos. | Pruebas de cierre, conteos y publicación pasan; ningún acceso a tablas/repositorios internos ajenos. |
| 6. Soporte y composición | Ubicar integraciones técnicas en `platform`; colocar en `composition` únicamente consultas que combinen módulos; completar configuración del composition root. | Notificaciones post-commit, archivos y consultas compuestas funcionan sin dependencias desde módulos hacia `composition`. |
| 7. Cierre | Ejecutar pruebas unitarias, API, integración y arquitectura; revisar endpoints/OpenAPI, documentación y migraciones; eliminar referencias obsoletas de paquetes tras validar los movimientos. | Build completo y arquitectura validada; diferencias de comportamiento inexistentes o documentadas y aprobadas. |

**Rutina por slice:** elegir un caso de uso pequeño; añadir/ajustar pruebas;
mover Command/Query, UseCase y Result al `core` del slice; mover Request,
Response, Endpoint y WebMapper a `http`; mover adaptadores a
`infrastructure`; actualizar composición de Spring; ejecutar pruebas del slice
y arquitectura antes de continuar. No mezclar una refactorización de paquetes
con cambios funcionales o de esquema de base de datos.

En la fase 1 se agregan los paquetes raíz y sus espacios `core/moduleapi` y
`core/port/out`, junto con reglas ArchUnit para el grafo acíclico de los cuatro
módulos y la independencia del dominio. Mientras las capacidades no se hayan
movido, la regla traduce los paquetes heredados a su módulo destino. Los
consumidores externos deben usar contratos de `core/moduleapi`; se permiten
únicamente puertos explícitos en `core/port/out` para invertir dependencias
entre módulos. Para eliminar dependencias inversas sin mover los slices todavía,
`electorado` define `ElectionRegistrationPort`, implementado por un adaptador en
`gestion`, y `gestion` define `TallyPort`, implementado por un adaptador en
`results`. Los acoplamientos de los adaptadores de `platform` se terminan de
aislar en la fase 6.

**Fase 2 implementada:** `identity`, `renap` y `registration` quedaron bajo
`electorado.domain`, `electorado.core`, `electorado.usecases` y
`electorado.infrastructure`. Los contratos consumidos desde otros módulos
(`IdentityQueryApi`, `RegistrationQueryApi`, `CitizenRegistry`,
`RegistrationSetupApi` y `ElectionRegistrationPort`) quedan publicados en
`electorado.core.moduleapi`; los repositorios y servicios técnicos permanecen
dentro del módulo. El endpoint de programación usa `RegistrationSetupApi` en
lugar de importar el repositorio o el modelo de cupos de `electorado`, y
ArchUnit verifica que los consumidores externos no accedan a paquetes internos
del módulo. Los casos de uso migrados reciben Commands/Queries y devuelven
Results, manteniendo las formas HTTP actuales.

**Fase 3 implementada:** `elections`, `venues`, `parties` y `candidacies`,
incluyendo sus flujos de revisión, quedaron organizados dentro de
`gestion.domain`, `gestion.core.moduleapi`, `gestion.usecases` y
`gestion.infrastructure`. Los contratos que consumen `voting` y `results`
exponen snapshots/resúmenes (`ElectionSnapshot`, `CandidacySummary`,
`PartySummary` y `VenueSnapshotApi`) en lugar de entidades de dominio; la
integración inversa de escrutinio permanece en el puerto explícito
`gestion.core.port.out.TallyPort`. ArchUnit verifica el grafo modular sin
ciclos, el acceso externo únicamente a esos contratos públicos y la ausencia
de los paquetes heredados de gestión. También se completaron las pruebas de
los consumidores y se reforzó la validación de estados de origen en los
registros de revisión. `mvn -q -f GT/pom.xml -Djacoco.skip=true test` pasa;
las pruebas que requieren Testcontainers no pudieron iniciar Docker porque el
cliente disponible usa una API incompatible.

**Fase 4 implementada:** `voting` quedó organizado en `voting.domain`,
`voting.core.moduleapi`, `voting.core.port.out`, `voting.usecases/<caso>/<core,http>`
y `voting.infrastructure`. Consulta de papeleta y emisión del voto consumen
únicamente contratos públicos de `gestion` y `electorado`; los contratos
publicados por `voting` no exponen entidades de dominio y ArchUnit verifica
la ausencia de paquetes heredados `voting.api` y `voting.features`.

**Fase 5 implementada:** `results` quedó organizado en `results.domain`,
`results.core.moduleapi`, `results.core.port.out`, `results.usecases/<caso>/<core,http>`
y `results.infrastructure`. Escrutinio, participación, publicación y consulta
publicaron sus casos de uso bajo `usecases`; los contratos externos usan
snapshots como `ResultLineSummary`, sin exponer entidades de dominio. ArchUnit
verifica que no dependan de HTTP ni de detalles de persistencia y que los
paquetes heredados `results.api` y `results.features` hayan sido eliminados.

**Fase 6 implementada:** archivos, notificaciones y soporte transversal quedaron
bajo `platform/files`, `platform/notifications` y `platform/shared`. Las
consultas que combinan módulos quedaron bajo `composition`; la descarga
combinada de archivos usa contratos públicos de `gestion` y repositorios
técnicos de `platform`, sin importar dominios internos. ArchUnit verifica la
eliminación de los paquetes heredados `files`, `notifications` y `shared`, y
que `composition` no dependa de entidades de dominio de los módulos de negocio.

**Fase 7 implementada:** se ejecutaron las verificaciones unitarias,
arquitectónicas y de cobertura; se generó el reporte JaCoCo y se alinearon
la configuración Docker/Compose, el README y los documentos C4/ADR/OpenAPI
con el sistema electoral. Los paquetes heredados no tienen referencias
pendientes y el build `./mvnw verify` queda como criterio final de cierre.

**Corrección de límites confirmada:** existen exactamente cuatro módulos de
negocio globales: `gestion`, `electorado`, `voting` y `results`. Los paquetes
`composition`, `configuration` y `platform` son infraestructura de soporte,
no módulos de negocio, y cada capacidad permanece dentro de su módulo mediante
subpaquetes `domain`, `core`, `usecases` e `infrastructure`. Los paquetes
heredados `candidacies`, `elections`, `identity`, `parties`, `registration`,
`renap`, `venues` y `config` quedaron eliminados.

La secuencia puede ejecutarse como cambios pequeños y revisables. Si una fase
falla, se corrige antes de avanzar; no se inicia una fase dependiente con
pruebas rojas.
