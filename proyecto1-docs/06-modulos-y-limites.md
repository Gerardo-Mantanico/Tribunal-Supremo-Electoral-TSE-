# 06 · Módulos y límites

## Decisión de organización

El sistema se organiza en **cuatro módulos de negocio** dentro de un único
monolito modular. Las capacidades que antes aparecían como módulos separados se
conservan como paquetes internos: así se reduce el número de límites públicos
sin mezclar casos de uso ni perder la organización por dominio.

En esta documentación, `gestion-electoral` es el nombre funcional del primer
módulo; `gestion` es el identificador de paquete Java utilizado en los
diagramas y ejemplos.

| Módulo | Capacidades internas | Responsabilidad |
|---|---|---|
| `gestion` (`gestion-electoral`) | `elections`, `venues`, `parties`, `candidacies`, `review` | Configurar elecciones, centros y mesas; administrar partidos, candidaturas y sus revisiones. |
| `electorado` | `identity`, `renap`, `registration` | Cuentas y acceso ciudadano, integración territorial/ciudadana con RENAP y padrón electoral. |
| `voting` | emisión de papeleta, selecciones y participación | Recibir el voto y preservar la separación entre identidad del votante y preferencias. |
| `results` | escrutinio, publicación y consultas públicas | Consolidar y presentar resultados y participación. |

`files`, `notifications`, `shared` y `configuration` son **soporte técnico transversal**,
no módulos de negocio adicionales ni bounded contexts. Se ubican bajo
`platform/` (excepto la configuración de arranque, en `configuration/`):
`platform/files`, `platform/notifications` y `platform/shared`. No contienen
reglas de negocio electoral. La metadata de archivos y la bitácora técnica de
notificaciones son propiedad de esos adaptadores; se mantienen en sus esquemas
de soporte.

## Estructura de los módulos

```text
TSE.GT/
├── gestion/
│   ├── domain/                      # Agregados/reglas agrupados por capacidad
│   ├── core/
│   │   ├── moduleapi/               # Contratos públicos del módulo
│   │   ├── port/out/                # Puertos compartidos entre slices
│   │   └── readmodel/
│   ├── usecases/<capacidad>/<caso>/{core,http}/
│   └── infrastructure/
├── electorado/
│   ├── domain/{identity,renap,registration}/
│   ├── core/{moduleapi,port/out,readmodel}/
│   ├── usecases/<capacidad>/<caso>/{core,http}/
│   └── infrastructure/
├── voting/
│   ├── domain/
│   ├── core/{moduleapi,port/out,readmodel}/
│   ├── usecases/<caso>/{core,http}/
│   └── infrastructure/
├── results/
│   ├── domain/
│   ├── core/{moduleapi,port/out,readmodel}/
│   ├── usecases/<caso>/{core,http}/
│   └── infrastructure/
├── composition/                     # Consultas que combinan módulos
├── platform/                        # Soporte técnico, no módulo de negocio
│   ├── files/
│   ├── notifications/
│   └── shared/
└── configuration/                   # Composition root Spring
```

Los cuatro módulos de negocio usan las capas `domain`, `core`, `usecases` e
`infrastructure`. Cada operación HTTP tiene un slice con `core` y `http`;
Requests/Responses se traducen en el Endpoint y no son modelos de entrada o
salida del caso de uso. La estructura se verifica con ArchUnit.

La uniformidad se refiere a la ubicación y responsabilidad de las capas, no a
crear directorios vacíos: `core/readmodel` y `core/exception`, por ejemplo, se
añaden solo si el módulo realmente necesita esos modelos o excepciones. Los
paquetes vacíos y las ubicaciones heredadas se eliminan. La evolución pendiente
de reglas de dominio y de otras fronteras queda documentada en
`16-plan-mejora-clean-ddd-vsa.md`.

Los cuatro módulos organizan sus capacidades bajo `domain`, `usecases` e
`infrastructure`; los casos de uso se agrupan por capacidad cuando ayuda a la
navegación. Los contratos externos viven en `<modulo>/core/moduleapi`, no en
APIs públicas por capacidad. `composition` es externo a los cuatro módulos,
solo combina contratos públicos y no se convierte en un quinto módulo de
negocio. Esta organización no crea paquetes globales de `controllers`,
`services` o `repositories`.

## Dependencias entre los cuatro módulos

Las flechas son dependencias de compilación hacia contratos `core.moduleapi`, nunca hacia
clases internas de otro módulo.

| Módulo consumidor | Puede depender de |
|---|---|
| `gestion` | `electorado.core.moduleapi` para validar ciudadanos y territorios |
| `electorado` | No importa `gestion`. Define puertos para estado de elección y snapshot de centros/mesas; adaptadores en `gestion` implementan esos puertos |
| `voting` | `gestion.core.moduleapi` para papeleta congelada y estado; `electorado.core.moduleapi` para habilitación/asignación del votante |
| `results` | `gestion.core.moduleapi`, `electorado.core.moduleapi` y `voting.core.moduleapi` para datos y conteos agregados |
| `platform` | Soporte técnico fuera del grafo de módulos de negocio; sus listeners pueden consumir eventos públicos sin ser dependencias de negocio de los productores |

Así se evita el ciclo `gestion` ↔ `electorado`: el puerto requerido por
`electorado.registration` se define del lado de `electorado`, y el adaptador
que lo implementa vive en `gestion`. El grafo de compilación queda acíclico:
`gestion` → `electorado`; `voting` → `gestion` + `electorado`; `results` →
`gestion` + `electorado` + `voting`.

Reglas:

1. Solo los cuatro módulos de negocio publican API de módulo, ubicada en
   `core/moduleapi`. Sus paquetes de capacidades son internos; no se importan
   desde otros módulos.
2. `gestion` puede coordinar `elections`, `venues`, `parties` y
   `candidacies` internamente, pero cada caso de uso sigue usando el dominio y
   los puertos apropiados, no llamando endpoints de otro slice.
3. `electorado` es dueño del padrón y de sus cupos congelados (`table_slot`).
   La configuración de centros/mesas pertenece a `gestion`; su adaptador
   implementa el puerto de snapshot definido por `electorado`.
4. `voting` es dueño de participación, papeletas y selecciones. Ninguna tabla,
   evento, log, API o reporte debe relacionar el CUI con las selecciones.
5. `results` obtiene datos de voto por contratos agregados; no consulta tablas
   internas de `voting` ni reconstruye preferencias a partir de identidades.
6. `platform.notifications` reacciona a eventos post-commit y no es dependencia
   de negocio de los productores. El módulo consumidor define el puerto de
   archivos en su núcleo; un adaptador en `platform.files` lo implementa sin
   filtrar el proveedor al dominio.
7. El grafo de los cuatro módulos debe ser acíclico. Las precondiciones de
   programación de elección se resuelven mediante puertos internos de `gestion`;
   las necesidades de `electorado.registration` hacia `gestion` se invierten
   con puertos definidos en `electorado`.

## Contratos de módulo (resumen)

| Módulo | Contratos que publica |
|---|---|
| `gestion.core.moduleapi` | Consulta/transición de elección; centros/snapshot; partidos aprobados; candidaturas y papeleta congelada; eventos de elección y revisión. |
| `electorado.core.moduleapi` | Consulta de ciudadano y territorio; consulta de asignación y conteos del padrón; puertos requeridos por `registration`; eventos de registro. |
| `voting.core.moduleapi` | Conteos agregados de papeletas por ámbito, sin CUI ni selecciones. |
| `results.core.moduleapi` | Consulta pública de resultados, si otra capacidad del sistema realmente la requiere; no se usa como API de escritura por otros módulos. |
| `platform` | Adaptadores técnicos de correo y almacenamiento; implementan puertos definidos por consumidores y no publican APIs de dominio. |

Los contratos se mantienen pequeños y estables: DTOs y eventos primitivos, no
entidades JPA ni repositorios.

## Persistencia

Los esquemas PostgreSQL descritos en `08-modelo-de-datos.md` son **espacios
internos de persistencia por capacidad**, no módulos de arquitectura separados.
La propiedad queda agrupada así:

- `gestion-electoral`: `elections`, `venues`, `parties`, `candidacies`.
- `electorado`: `identity`, `renap`, `registration`.
- `voting`: `voting`.
- `results`: `results`.
- Adaptadores técnicos: `files` y `notifications`.

No hay llaves foráneas entre esquemas. Cada módulo de negocio es dueño de sus
tablas y las capacidades internas del mismo módulo coordinan a través de
contratos internos/servicios de aplicación. La segmentación y su futuro de
extracción se detallan en `08c`.

## Comunicación

| Mecanismo | Uso |
|---|---|
| Llamada síncrona a `core/moduleapi` | Validar estado, consultar padrón/asignación o leer papeleta congelada. |
| Coordinación interna | Casos de uso dentro del mismo módulo; evita exponer contratos innecesarios. |
| Evento post-commit | Notificaciones y consecuencias no críticas. |
| Evento dentro de transacción | Escrutinio de cierre cuando el requisito exige atomicidad local. |

## Verificación automática

ArchUnit debe comprobar que existen exactamente cuatro módulos de negocio,
que sus dependencias son acíclicas y solo cruzan por `core.moduleapi`, que
`domain` no depende de Spring/JPA y que ningún módulo accede a las tablas o
repositorios de otro. Los paquetes `platform` se verifican aparte como
adaptadores: no deben importar dominio interno.
