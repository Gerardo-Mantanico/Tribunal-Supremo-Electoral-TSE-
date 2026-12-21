# Plan de mejora: Clean Architecture, DDD y VSA

## Propósito

Este plan mejora los límites internos de la arquitectura ya organizada bajo
`gestion`, `electorado`, `voting`, `results`, `platform` y `composition`. No es
una segunda migración de paquetes: el código ya tiene módulos, slices y capas.
El trabajo pendiente es unificar la estructura de los cuatro módulos de
negocio, cerrar fugas entre capas y hacer que las reglas de negocio estén
expresadas y probadas en el dominio.

La estructura canónica se aplica a `gestion`, `electorado`, `voting` y
`results`:

```text
<modulo>/
├── domain/
├── core/
│   ├── moduleapi/
│   ├── port/out/
│   ├── readmodel/
│   └── exception/
├── usecases/
│   └── <capacidad>/<caso>/
│       ├── core/
│       └── http/
└── infrastructure/
    ├── persistence/
    └── <adaptadores técnicos necesarios>/
```

La consistencia requerida es la de capas y ubicación de responsabilidades, no
la presencia de directorios vacíos: solo se conservan subpaquetes que contengan
código o una frontera realmente utilizada. Los directorios vacíos/no usados se
eliminan. `platform/files`, `platform/notifications`, `platform/shared`,
`composition` y `configuration` quedan fuera de esta plantilla; no son módulos
de negocio según los límites acordados.

La refactorización debe preservar rutas HTTP, contratos JSON, reglas actuales,
esquemas y migraciones, salvo cambios aprobados por separado. Se hará de forma
incremental, un slice por vez.

## Estado inicial observado al crear el plan

- Los paquetes por operación ya expresan VSA, por ejemplo
  `gestion/usecases/elections/createelection/{core,http}`.
- Los cuatro módulos de negocio ya tienen sus paquetes raíz y capas
  principales, pero se debe comprobar que las subcapas se usen con el mismo
  criterio. El objetivo no es crear `readmodel`, `exception` u otras carpetas
  vacías cuando no haya una responsabilidad que ubicar allí.
- Algunos handlers de `core` dependen de modelos HTTP. `CreateElectionHandler`
  recibe `CreateElectionRequest` y devuelve `CreateElectionResponse`;
  `CreateCenterHandler` también recibe `CreateCenterRequest`.
- `RegisterVoterHandler` implementa directamente la regla de edad y
  habilitación, aunque `electorado.domain` ya declara `EligibilityPolicy`.
- `Election` contiene una invariante de fechas y `Party` valida algunos campos,
  pero otras reglas y transiciones deben revisarse para asegurar que el dominio
  sea su propietario.
- `ModuleBoundaryTest` verifica límites modulares y algunas capas, pero todavía
  no impide de manera general que cualquier `usecases.*.core` importe `http`.
- Hay anotaciones de Spring en handlers de aplicación. Se debe decidir y
  documentar si se conservan como una concesión pragmática o se trasladan a la
  composición/transacción exterior, sin alterar la atomicidad existente.

## Objetivos y límites

1. Los casos de uso reciben Commands/Queries independientes de HTTP y devuelven
   Results o modelos de lectura independientes de HTTP.
2. Los Endpoints convierten HTTP a modelos de entrada y los resultados de
   aplicación a respuestas HTTP; no contienen reglas ni acceso a repositorios.
3. Las invariantes y políticas de negocio viven en el dominio y se prueban sin
   Spring, base de datos ni servidor web.
4. Los slices siguen siendo unidades verticales por operación; las consultas
   pueden usar proyecciones propias sin cargar agregados cuando no necesiten
   reglas de escritura.
5. Se conservan los límites entre módulos: consumo externo mediante contratos
   publicados y sin acceso a entidades JPA o dominio interno de otro módulo.

No se busca añadir capas o abstracciones a cada clase por cumplir una plantilla.
Tampoco se cambiarán reglas de negocio, endpoints, formato de datos o esquema de
persistencia como parte de esta refactorización.

## Fases

### Fase 0 — Línea base e inventario de estructura

- Registrar el estado de Git y separar explícitamente cambios ya existentes
  del trabajo de esta iniciativa.
- Ejecutar la compilación y pruebas disponibles; registrar fallos previos,
  pruebas que requieren Docker y resultados de arquitectura.
- Inventariar imports entre `domain`, `usecases.*.core`, `usecases.*.http`,
  `infrastructure` y módulos vecinos.
- Comparar el árbol de los cuatro módulos con la plantilla canónica, anotando
  paquetes fuera de lugar, duplicados, directorios vacíos y adaptadores que no
  pertenezcan al módulo.

**Salida:** baseline reproducible y matriz de diferencias por módulo.

### Fase 1 — Unificar y limpiar la estructura de módulos

- Corregir las diferencias de ubicación para que los cuatro módulos usen
  `domain`, `core`, `usecases` e `infrastructure` con el mismo significado.
- Mantener `core/moduleapi` para contratos publicados y `core/port/out` para
  puertos de salida; ubicar `readmodel` y `exception` ahí únicamente si existen
  modelos/errores propios del módulo que lo justifiquen.
- Mantener cada caso de uso en
  `usecases/<capacidad>/<caso>/{core,http}`. No dejar endpoints o handlers
  funcionales en carpetas raíz alternativas.
- Ubicar persistencia bajo `infrastructure/persistence` y los demás
  adaptadores bajo `infrastructure/<tipo>`; evitar mezclar modelos JPA con
  entidades del dominio.
- Eliminar directorios de negocio vacíos/no usados o paquetes antiguos
  duplicados, después de confirmar que no contienen clases ni referencias.
  No eliminar carpetas de soporte fuera de alcance (`platform`,
  `composition`, `configuration`).
- Actualizar imports, configuración Spring, pruebas y reglas ArchUnit junto
  con cada movimiento. No cambiar endpoints, contratos o esquemas por mover
  paquetes.

**Salida:** los cuatro módulos siguen una sola convención estructural, no hay
paquetes alternativos/obsoletos ni directorios vacíos mantenidos solo para
parecerse al árbol.

### Fase 2 — Invertir dependencias entre HTTP y aplicación

Por cada slice seleccionado:

1. Crear o completar un `Command`/`Query` bajo `core`, con los datos que el
   caso de uso realmente necesita.
2. Cambiar el handler para recibir ese modelo y devolver un `Result` propio.
   `core` no importa `Request`, `Response`, tipos de Spring Web ni modelos de
   persistencia.
3. Hacer que el Endpoint traduzca la petición HTTP al Command/Query y el
   Result al Response. Mantener validación de sintaxis/forma en HTTP; mantener
   validación de reglas de negocio en el dominio/caso de uso.
4. Agregar pruebas unitarias del caso de uso usando solo sus puertos y modelos,
   y pruebas del Endpoint para validar el mapeo y el contrato HTTP.

**Primeros candidatos:** `createelection`, `managecenters`,
`managetables`, `updateelectiondates`, `registerparty`,
`reviewparty`, `registercandidacy` y `reviewcandidacy`.

**Salida:** una regla ArchUnit general impide imports de
`..usecases..core..` hacia `..usecases..http..`; los handlers revisados no
reciben Requests ni devuelven Responses HTTP.

### Fase 3 — Consolidar reglas e invariantes DDD

- Revisar cada regla de negocio identificada en handlers y decidir si pertenece
  a una entidad/agregado, un Value Object o una política de dominio. No mover
  validaciones puramente HTTP ni coordinación de servicios al dominio.
- Implementar y probar `EligibilityPolicy` como política pura; inyectarla en
  `RegisterVoterHandler` para reemplazar la verificación duplicada de
  habilitación, fecha de nacimiento y edad mínima. Mantener explícita la zona
  horaria de negocio (`America/Guatemala`) y probar fechas límite.
- Revisar transiciones de estado de `Election`, reglas de `Party` y
  `Candidacy`, y restricciones de `Selection`. Las operaciones inválidas
  deben rechazarse desde el dominio, no depender únicamente del Endpoint o de
  restricciones de base de datos.
- Identificar los agregados y sus límites por capacidad; los repositorios
  cargan/guardan agregados para comandos. No crear agregados artificiales para
  consultas o datos de solo lectura.
- Revisar tipos compartidos en contratos de módulo (por ejemplo, estados o
  posiciones) para evitar que un modelo público se convierta accidentalmente
  en el modelo interno de otro dominio. Cambiarlo solo si el límite queda más
  claro y las dependencias siguen siendo acíclicas.

**Salida:** reglas documentadas con pruebas unitarias del dominio; casos de uso
orquestan esas reglas mediante puertos, sin volver a implementarlas.

### Fase 4 — Uniformar slices VSA y sus responsabilidades

- Inventariar cada operación de negocio y verificar que su código de
  aplicación y adaptadores de entrada pertenezcan al slice de esa operación.
- En slices de consulta, mantener Queries y modelos de lectura propios; permitir
  proyecciones SQL/JPA en infraestructura del módulo propietario, sin exponer
  entidades JPA ni consultar esquemas internos de otros módulos.
- Eliminar dependencias directas entre slices. Si una operación necesita
  reutilizar comportamiento, mover el contrato a un puerto/API del módulo o
  extraer una política compartida únicamente cuando el lenguaje y la regla
  realmente sean comunes.
- Revisar las anotaciones `@Service` y `@Transactional` de los casos de uso.
  Adoptar una decisión consistente: conservarlas documentando la dependencia
  técnica mínima, o mover el límite transaccional al borde/configuración. En
  cualquiera de las opciones, preservar atomicidad, eventos post-commit y
  transacciones concurrentes.

**Salida:** cada slice tiene dueño claro de comando/query, orquestación,
adaptador HTTP y acceso a datos; no hay acoplamientos entre slices que eludan
los contratos del módulo.

### Fase 5 — Reglas automáticas, pruebas y documentación

- Ampliar `ModuleBoundaryTest` con reglas ArchUnit para:
  - `domain` sin dependencias de Spring, JPA, HTTP, infraestructura o casos de
    uso;
  - `usecases.*.core` sin dependencias HTTP/JPA/infrastructure;
  - Endpoints sin dependencias directas a repositorios;
  - slices sin dependencias directas entre sí;
  - dependencias entre módulos limitadas al grafo y contratos aprobados.
- Probar tres niveles por slice modificado: dominio puro, caso de uso con
  puertos simulados y adaptador HTTP. Ejecutar integración para los flujos que
  dependen de restricciones, concurrencia, transacciones o eventos.
- Ejecutar `./mvnw -f GT/pom.xml test` durante la iteración y
  `./mvnw -f GT/pom.xml verify` al cierre, atendiendo y documentando cualquier
  limitación de Docker/Testcontainers del entorno.
- Alinear `proyecto1-docs/06-modulos-y-limites.md`,
  `proyecto1-docs/07-arquitectura.md`, `proyecto1-docs/07b-mapa-slices-vsa-clean.md`
  y este plan con el estado real del código. Corregir afirmaciones de
  migraciones pendientes que ya no correspondan.

**Salida:** build y reglas de arquitectura pasan; endpoints y persistencia
mantienen comportamiento; documentación describe el código real.

## Orden recomendado de ejecución

Primero comparar los árboles de los cuatro módulos y corregir un módulo piloto
(por ejemplo, `gestion`) para acordar la convención concreta. Aplicar después
la misma estructura a `electorado`, `voting` y `results`, con pruebas tras cada
movimiento. Una vez unificadas las capas, tomar `createelection` como piloto
para invertir las dependencias HTTP/aplicación y replicar el patrón slice por
slice. Después abordar reglas de dominio y las operaciones sensibles de
empadronamiento y voto. No refactorizar todos los módulos en un solo cambio.

Cada cambio debe incluir, en el mismo PR:

- el ajuste del slice;
- pruebas de dominio/caso de uso/adaptador pertinentes;
- regla de arquitectura si protege una nueva frontera;
- actualización documental solo cuando cambie una decisión o descripción
  compartida.

## Avance de aplicación

- Los cuatro módulos de negocio conservan las mismas capas base. Se retiraron
  paquetes vacíos residuales (`voting.api`, `voting.features`,
  `results.api`, `results.features` y `electorado.core.exception`); no se
  agregaron directorios `readmodel`/`exception` sin contenido.
- Los casos de uso de escritura de `gestion` reciben Commands del paquete
  `core`; los Endpoints traducen Requests. Las consultas que accedían
  directamente a repositorios desde HTTP ahora pasan por handlers del slice.
- `ModuleBoundaryTest` comprueba la estructura común, la existencia de `core`
  para cada paquete HTTP, que `core` no dependa de HTTP/infraestructura y que
  los Endpoints no accedan a repositorios o infraestructura.
- La política de elegibilidad de ciudadanos y candidatos quedó fuera de los
  handlers. `Election` ahora controla sus transiciones principales y las
  entidades `Party`/`Candidacy` validan sus transiciones de revisión.
- Se mantiene `@Service`/`@Transactional` en los handlers como decisión
  pragmática de composición con Spring; los casos de uso no dependen de Spring
  Web, validación HTTP, JPA ni adaptadores de infraestructura.

## Criterios de aceptación final

- Ningún handler de aplicación depende de Request/Response HTTP.
- Las reglas centrales pueden probarse sin infraestructura.
- Cada operación conserva su ruta, contrato y semántica observables.
- Los límites modulares y el grafo acíclico siguen protegidos por pruebas.
- los cuatro módulos de negocio siguen la misma plantilla y no quedan
  directorios vacíos/no usados ni paquetes alternativos obsoletos.
- las consultas no cruzan límites de propiedad de datos.
- Pasan pruebas y build; cualquier limitación ambiental queda distinguida de
  fallos de código.
- La documentación de arquitectura y estado ya no contradice la estructura
  existente.
