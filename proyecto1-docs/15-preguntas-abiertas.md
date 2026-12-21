# 15 · Ambigüedades del enunciado y decisión propuesta

Conviene **confirmarlas con el docente** (o documentarlas como supuestos en el manual técnico).

| # | Ambigüedad | Decisión propuesta |
|---|---|---|
| 1 | "Inicia sesión con su CUI y contraseña" aplica a ciudadanos; admin y revisores no tienen CUI definido | `account.login` = CUI para ciudadanos; usuario/correo configurable para staff. Endpoint único de login |
| 2 | ¿Un revisor/admin puede ser también ciudadano? | No: cuentas de staff separadas; no tienen CUI |
| 3 | ¿Puede un representante de un partido ser candidato de **otro** partido? | Sí está permitido por el texto (solo se prohíbe ser candidato de **su** partido); mantener la restricción "una candidatura activa por elección" |
| 4 | "Cada municipio con centros tiene ≥1 candidatura a alcaldía aprobada" — ¿de cualquier partido? | Sí, de cualquier partido |
| 5 | Mesa asignada: ¿puede el candidato empadronarse? | Sí; no hay regla en contra |
| 6 | Criterio de asignación de mesa | Propuesta: **llenado secuencial** por código de centro/mesa dentro del municipio (primera mesa con cupo). Alternativas: balanceo (menor ocupación), aleatorio. Documentar en ADR-004 |
| 7 | Porcentaje de **participación**: ¿sobre qué base? | `papeletas_aceptadas / empadronados` del ámbito; **abstención** = `100 − participación` (dos decimales) |
| 8 | Participación por ámbito: ¿cómo se sabe el municipio de una papeleta? | `ballot.municipality_code` (municipio asignado de la mesa del votante); departamento derivado del catálogo local |
| 9 | Plazo de **corrección** de OBSERVADO | "Plazo correspondiente" = el mismo límite de inscripción de partidos (partidos) o candidaturas (candidaturas) |
| 10 | ¿Revisar cuenta con plazo vencido? | Sí: revisar depende solo de CONFIGURACION, no del plazo |
| 11 | Consultar resultados preliminares en PUBLICADA | La matriz dice **No**; en PUBLICADA se consultan los definitivos |
| 12 | Elección "no puede cancelarse" y "una sola no PUBLICADA" | Índice único parcial en BD |
| 13 | Edad ≥ 18 al **inicio de la jornada** | Calcular con `voting_start` en America/Guatemala, no con la fecha actual |
| 14 | Fechas RENAP en UTC o local | Revisar OpenAPI; normalizar a `Instant`/`LocalDate` explícito |
| 15 | Escrutinio "automático" al cerrar pero el cierre lo ejecuta el admin manualmente | Admin dispara `close`; el escrutinio corre dentro de esa transacción (sin botón aparte) |
| 16 | ¿Se conservan los votos en blanco por ámbito en resultados? | Sí: línea con `candidacy_id = NULL` (blanco) por cargo y ámbito |
| 17 | Solicitudes "fuera de la elección" al programar | Marcar con bandera `excluded = true` (o estado derivado) sin cambiar su estado de revisión |
| 18 | "Una base de datos con propiedad por módulo" | Un clúster PostgreSQL con propiedad de datos en los cuatro módulos (`gestion`, `electorado`, `voting`, `results`). Se conservan esquemas por capacidad como namespaces internos, sin FK entre esquemas. |
| 19 | Versión de Spring Boot 4.x / Java 25 | Confirmar combinación validada con el docente |
| 20 | Hash de contraseñas | BCrypt (o Argon2) |
