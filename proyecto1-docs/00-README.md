# Proyecto 1 — Sistema Electoral Simulado (TSE)

**Universidad de San Carlos de Guatemala**
**Facultad de Ingeniería — Escuela de Ciencias y Sistemas**
Curso: Software Avanzado · Escuela de Vacaciones Diciembre 2026
**Fecha de entrega: 21 de diciembre de 2026, 18:00 (proyecto individual)**

---

## Qué contiene este paquete

Este paquete es el enunciado del Proyecto 1 desglosado en documentos de trabajo: requerimientos funcionales (RF), no funcionales (RNF), casos de uso (UC), reglas de negocio y el plan de implementación para un **monolito modular con VSA + Clean Architecture**.

| Archivo | Contenido |
|---|---|
| `01-contexto-y-alcance.md` | Resumen del problema, alcance, actores y glosario |
| `02-reglas-de-negocio.md` | Máquina de estados, calendario, matriz operación × estado, visibilidad |
| `03-requerimientos-funcionales.md` | RF-01 … RF-xx agrupados por módulo y capacidad interna, con trazabilidad al enunciado |
| `04-requerimientos-no-funcionales.md` | RNF de arquitectura, seguridad, pruebas, DevOps |
| `05-casos-de-uso.md` | UC-01 … UC-xx con actor, precondiciones, flujo y errores |
| `06-modulos-y-limites.md` | Los cuatro módulos de negocio, capacidades internas, API pública y dependencias |
| `07-arquitectura.md` | Monolito modular + VSA + Clean: estructura objetivo basada en `docs/architecture.md`, reglas y enforcement |
| `07b-mapa-slices-vsa-clean.md` | Mapa UC → módulo → capacidad/slice VSA → capa Clean → tablas |
| `08-modelo-de-datos.md` | Esquemas internos por capacidad, agrupados bajo los cuatro módulos, tablas y restricciones |
| `08b-justificacion-de-tablas.md` | Por qué cada tabla es así + trazabilidad a RF, UC y enunciado + hallazgos |
| `08c-segmentacion-para-microservicios.md` | Reglas de segmentación, auditoría de costuras, cambios al modelo y ruta de extracción |
| `09-integraciones-externas.md` | RENAP, correo y almacenamiento (adapters) |
| `10-consistencia-y-privacidad-voto.md` | Una papeleta por ciudadano, concurrencia, anonimato |
| `11-api-endpoints.md` | Borrador de endpoints REST agrupados por los cuatro módulos |
| `12-estrategia-de-pruebas.md` | Unitarias, API, integración con Testcontainers, JaCoCo |
| `13-plan-de-implementacion.md` | Plan de entrega y ruta futura de reorganización de paquetes por fases |
| `14-entregables-checklist.md` | Checklist de entrega y datos ficticios mínimos |
| `15-preguntas-abiertas.md` | Ambigüedades del enunciado y decisión propuesta |
| `adr/` | ADR-001 … ADR-005 (borradores listos para completar) |

## Orden de lectura sugerido

1. `01` → `02` (entender el dominio)
2. `03` → `05` (qué hay que construir)
3. `06` → `07` → `08` (cómo se diseña)
4. `09` → `10` (las partes críticas: integraciones y voto)
5. `12` → `13` → `14` (cómo probar, en qué orden construir y qué entregar)

## Decisiones de diseño en una línea

- **Java + Spring Boot**, Maven Wrapper, Spring MVC, OpenAPI/Swagger UI.
- **Monolito modular**: cuatro módulos de negocio (`gestion`, `electorado`, `voting`, `results`), APIs públicas explícitas y dependencias acíclicas. Capacidades como elecciones, RENAP o empadronamiento quedan como paquetes internos, no módulos adicionales.
- **Dentro de cada módulo**: Clean Architecture y puertos/adaptadores (`domain`, `core`, `usecases`, `infrastructure`); un slice VSA por caso de uso en `usecases/<capacidad>/<caso>/{core,http}`, con Commands/Queries y REPR en el borde HTTP.
- **Consultas que combinan módulos**: `composition` consume contratos `core/moduleapi`; no es un quinto módulo ni contiene reglas de escritura.
- **Soporte transversal**: archivos, notificaciones y utilidades técnicas viven en `platform`; no son módulos de negocio ni contienen reglas electorales.
- **Adapters** para RENAP, correo (SMTP) y almacenamiento (S3 compatible).
- **Consistencia** con transacciones locales + restricciones únicas en base de datos.
- **Privacidad del voto** separando `participacion` de `papeleta` sin ningún enlace entre ambas.

---

*Luis Gerardo Marcelino Tax Mantanico — Carnet 201930539*
