# ADR-001 · Cuatro módulos de negocio y estilo arquitectónico

- **Estado:** Aceptado
- **Fecha:** 2026-12-18

## Contexto
El sistema cubre identidad, RENAP, inscripción de partidos y candidaturas, empadronamiento, centros/mesas, votación y resultados. Se mantiene la arquitectura de **monolito modular**, VSA/REPR, APIs públicas, dependencias acíclicas y propiedad de datos. Para reducir la fragmentación, se consolidan las capacidades en cuatro módulos de negocio; `files`, `notifications` y `shared` son soporte técnico, no módulos de negocio.

## Opciones consideradas
1. **Monolito en capas tradicional** (controller/service/repository globales): rápido, pero sin límites; incumple el enunciado.
2. **Monolito modular con cuatro módulos de negocio + Clean/hexagonal dentro de cada módulo + VSA por caso de uso** *(elegida)*.
3. **Microservicios**: aislamiento máximo, costo operativo e inconsistencias distribuidas injustificados para el alcance.

## Decisión
Se adopta la opción 2 con estos cuatro módulos y se adapta la distribución de
paquetes descrita en `../../docs/architecture.md`: `domain`, `core`,
`usecases/<capacidad>/<caso>/{core,http}` e `infrastructure`. `composition`
contiene solo consultas que combinan módulos; `platform` conserva adaptadores
técnicos. Esta decisión documenta la estructura objetivo; su aplicación al
código se hará por fases según `13-plan-de-implementacion.md`.

Los contratos que cruzan un límite modular se publican en
`<modulo>/core/moduleapi`; los puertos compartidos del módulo en
`<modulo>/core/port/out` y los exclusivos de un slice dentro de su `core`.

Los cuatro módulos son:

| Módulo | Capacidades internas |
|---|---|
| `gestion` | `elections`, `venues`, `parties`, `candidacies`, `review` |
| `electorado` | `identity`, `renap`, `registration` |
| `voting` | voto, papeleta, selecciones y participación |
| `results` | escrutinio, publicación y consultas |

`files`, `notifications` y `shared` quedan en `platform` como soporte técnico
transversal. Las capacidades conservan nombres internos bajo los paquetes
`domain`, `usecases` e `infrastructure`; no son módulos públicos
independientes.

Criterios para los límites:
- **Cohesión del lenguaje:** elecciones, centros, partidos y candidaturas forman el flujo de gestión electoral; cada capacidad conserva sus invariantes dentro de `gestion`.
- **Invariantes y transacciones:** el padrón y la ocupación de mesa deben confirmarse juntos → `registration` es capacidad de `electorado` y mantiene los cupos en su propio esquema, usando un snapshot recibido de `gestion`.
- **Identidad del electorado:** cuentas, consultas RENAP y empadronamiento se agrupan en `electorado`, que ofrece un contrato público único.
- **Privacidad:** `voting` es dueño de `participation` y `ballot` y aísla el voto del resto.
- **Dependencias:** solo hay cuatro APIs de módulo; las capacidades hermanas colaboran internamente y los módulos distintos no importan clases internas.
- **Datos:** los esquemas por capacidad (`identity`, `registration`, etc.) se conservan como namespaces internos agrupados bajo los cuatro módulos; sin FK entre esquemas.
- **Persistencia:** el modelo objetivo separa entidades de dominio y entidades JPA; mappers y repositorios técnicos quedan en `infrastructure`.

## Consecuencias
**Positivas:** límites verificables con ArchUnit, evolución a servicios posible, tests aislados.
**Negativas:** más código de mapeo y más disciplina; eventos y puertos añaden indirección.
**Riesgos:** sobre-ingeniería con poco tiempo → mitigación: recortes definidos en `13-plan-de-implementacion.md`.

## Verificación
- `ArchitectureTest`: exactamente cuatro módulos de negocio, sin ciclos, dependencias cruzadas solo por sus APIs públicas, `domain` sin Spring y soporte técnico sin dependencias hacia dominio interno.
