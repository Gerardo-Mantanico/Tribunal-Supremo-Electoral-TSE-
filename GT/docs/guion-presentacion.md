# Guion de presentación — Sistema Electoral TSE (Proyecto 1, Software Avanzado)

> Duración estimada: 12–15 minutos. Los textos entre corchetes `[...]` son
> indicaciones de qué mostrar en pantalla.

---

## 1. Introducción (1 min)

"Buenas. Vamos a presentar el backend del sistema electoral del TSE, una
simulación académica inspirada en las elecciones de 2027.

El sistema centraliza todo el proceso electoral: la inscripción de partidos,
el registro y la revisión de candidaturas, el empadronamiento de ciudadanos,
la preparación de centros y mesas, la emisión del voto y la publicación de
resultados.

El enunciado pedía tres cosas concretas a nivel técnico:
1. Un **monolito modular** con límites de dominio claros.
2. Integración con servicios externos: **RENAP** para consultar ciudadanos,
   **correo** para notificaciones y un **almacenamiento de archivos**.
3. Que todo se construya, se pruebe y se ejecute en **contenedores**."

[Mostrar el diagrama de flujo del enunciado: CONFIGURACIÓN → PROGRAMADA →
ABIERTA → CERRADA → PUBLICADA]

"La elección avanza por estados. El estado decide qué operaciones están
permitidas, y las fechas límite las restringen dentro de cada fase."

---

## 2. Cómo se desarrolló el proyecto (2 min)

"No empezamos escribiendo código: empezamos documentando."

[Mostrar la carpeta `docs/proyecto1-docs/`]

"Primero analizamos el enunciado y lo convertimos en documentos de trabajo:
contexto y alcance, reglas de negocio, requerimientos funcionales y no
funcionales, casos de uso, modelo de datos, integraciones, estrategia de
pruebas y un plan de implementación por días.

Las decisiones importantes se registraron como **ADR**, que son registros de
decisiones de arquitectura. Tenemos cinco:
- ADR-001: los límites de los módulos y el estilo de arquitectura.
- ADR-002: el servicio de notificaciones.
- ADR-003: el servicio de archivos.
- ADR-004: el criterio para asignar mesa a un ciudadano.
- ADR-005: la estrategia de integración con RENAP.

En el ADR-001 comparamos tres opciones:
1. Un monolito en capas tradicional (controller, service, repository
   globales). Es rápido de hacer, pero no tiene límites y no cumple el
   enunciado.
2. Microservicios. Dan el mayor aislamiento, pero el costo operativo y la
   consistencia distribuida no se justifican para este alcance.
3. **Monolito modular, con Clean Architecture dentro de cada módulo y VSA por
   caso de uso.** Esta fue la opción que elegimos.

Para implementar seguimos un principio: **primero lo vertical**. Antes de tener
todos los módulos a medias, armamos un flujo completo de punta a punta:
registro, luego login, luego crear la elección. Después fuimos profundizando
día por día:
- Día 1: cimientos, Docker Compose, Flyway, seguridad con JWT e integración
  con RENAP.
- Día 2: elecciones con su máquina de estados, y centros y mesas.
- Día 3: archivos en MinIO, correo con Mailpit, partidos, candidaturas y
  revisión.
- Día 4: programar la elección, empadronamiento y voto.
- Día 5: escrutinio, resultados en JSON y PDF, pruebas e imagen Docker.

El historial de git refleja ese avance: primero la base, luego un refactor
para uniformar la arquitectura de todos los módulos, después el cierre de los
requerimientos, la importación de catálogos desde RENAP, la validación del
flujo completo y, al final, la publicación de la imagen en Docker Hub."

---

## 3. Stack tecnológico (30 s)

"Usamos Java 25 y Spring Boot 4, PostgreSQL 17 con Flyway para las
migraciones, Spring Security con JWT, MinIO como almacenamiento compatible con
S3, Mailpit como servidor SMTP de pruebas, PDFBox para exportar resultados y
OpenAPI con Swagger para documentar la API.

Para las pruebas usamos JUnit 5, MockMvc, Testcontainers con un PostgreSQL
real y ArchUnit para verificar la arquitectura."

---

## 4. Monolito modular: los módulos (1.5 min)

[Mostrar el árbol de `src/main/java/TSE/GT`]

"El sistema es **una sola aplicación desplegable**, dividida en cuatro módulos
de negocio:

| Módulo | Qué contiene |
|---|---|
| `gestion` | elecciones, centros y mesas, partidos, candidaturas y revisión |
| `electorado` | identidad, integración con RENAP y empadronamiento |
| `voting` | papeleta, emisión del voto y participación |
| `results` | escrutinio, publicación y consultas de resultados |

Además hay tres paquetes de soporte que no son de negocio:
- `platform`: archivos, notificaciones y utilidades compartidas.
- `composition`: consultas que combinan información de varios módulos.
- `configuration`: configuración de Spring y Flyway.

Las dependencias entre módulos van en un solo sentido y no forman ciclos:

```
gestion    -> electorado
voting     -> gestion, electorado
results    -> gestion, electorado, voting
electorado -> (ninguno)
```

Hay tres reglas:
1. Un módulo **solo** se comunica con otro a través de su contrato público,
   que está en `core/moduleapi`. Nadie importa el `domain`, los `usecases`,
   la `infrastructure` ni las entidades JPA de otro módulo.
2. **Cada módulo es dueño de sus datos**: cada capacidad tiene su propio
   esquema en PostgreSQL con sus migraciones Flyway, y no hay llaves foráneas
   entre esquemas. Entre módulos solo viajan identificadores.
3. Estas reglas **no dependen de la buena voluntad** del equipo: se verifican
   con ArchUnit en cada build."

[Mostrar `ModuleBoundaryTest`, el mapa `ALLOWED_DEPENDENCIES`]

---

## 5. Cómo aplicamos Clean Architecture (2 min)

"Dentro de cada módulo aplicamos Clean Architecture, también llamada
arquitectura hexagonal. La regla central es la **regla de dependencia**: el
código depende hacia adentro. El dominio no conoce Spring, ni JPA, ni HTTP.

Todos los módulos tienen la misma estructura:

```
<modulo>/
  domain/            -> entidades, value objects y políticas de negocio (Java puro)
  core/
    moduleapi/       -> contrato público hacia otros módulos
    port/out/        -> puertos de salida: interfaces que el núcleo necesita
    event/           -> eventos del módulo
  usecases/          -> casos de uso (los slices de VSA)
  infrastructure/    -> adaptadores: JPA, RENAP, JWT, BCrypt, etc.
```

- El **dominio** contiene las reglas. Por ejemplo, `CitizenEligibilityPolicy`
  valida que el ciudadano tenga 18 años al inicio de la jornada.
- Los **puertos** son interfaces. El caso de uso dice "necesito guardar un
  empadronamiento" y define `VoterRegistrationRepository`, pero no sabe nada de
  JPA.
- La **infraestructura** implementa esos puertos: `TableSlotRepositoryAdapter`
  usa Spring Data JPA y convierte entre la entidad JPA y el objeto de dominio.

¿Qué ganamos con esto?
- Podemos **cambiar un detalle técnico sin tocar el negocio**. Por ejemplo,
  los archivos tienen dos adaptadores, `MinioFileStorageAdapter` y
  `LocalFileStorageAdapter`, que implementan el mismo puerto
  `FileStoragePort`.
- Podemos **probar el negocio sin base de datos**, solo reemplazando los
  puertos con dobles de prueba.

Y esto también lo verifica ArchUnit: hay una regla que falla el build si una
clase de `domain` importa algo de `org.springframework`, `jakarta.persistence`
o `jakarta.validation`."

---

## 6. Cómo aplicamos VSA (Vertical Slice Architecture) (1.5 min)

"Clean Architecture organiza el código **por capas**. VSA lo organiza **por
caso de uso**. Las combinamos: las capas de Clean nos dan la dirección de las
dependencias, y VSA decide cómo se agrupa el código.

En lugar de tener un `VoterService` gigante con veinte métodos, cada caso de
uso es su propio paquete, una **rebanada vertical** que contiene todo lo que
ese caso necesita:

```
usecases/<capacidad>/<caso_de_uso>/
   core/   -> Command o Query, Handler (el caso de uso) y Result
   http/   -> Endpoint, Request y Response
```

Dentro de cada slice usamos el patrón **REPR** (Request, Endpoint, Response) en
la parte HTTP, y **Command → Handler → Result** en el núcleo.

La regla es que `core` nunca depende de `http`. El Endpoint traduce HTTP a un
Command y el Result a un Response. Así el Handler no sabe que existe una API
REST.

Las ventajas:
- Para agregar una funcionalidad se crea un slice nuevo, sin modificar los
  existentes.
- Todo lo que hay que entender de un caso de uso está en una sola carpeta.
- Hay menos conflictos al trabajar en paralelo.

ArchUnit también verifica esto: cada paquete `http` debe tener su paquete
`core` correspondiente, y `core` no puede importar `http`."

---

## 7. Un módulo en concreto: `electorado` y el empadronamiento (3–4 min)

"Para ver cómo se aplica todo esto, vamos a recorrer un caso de uso real:
**empadronar a un ciudadano**, en el módulo `electorado`."

[Mostrar el árbol de `electorado/`]

"El módulo `electorado` tiene tres capacidades: `identity` (cuentas, login y
JWT), `renap` (la integración con el registro de ciudadanos) y `registration`
(el empadronamiento). Es el módulo base: **no depende de ningún otro**."

### 7.1 La regla de negocio

"Un ciudadano se empadrona en una elección. Para eso:
- La elección tiene que estar en estado PROGRAMADA y antes del límite de
  empadronamiento.
- El ciudadano no puede estar empadronado ya en esa elección.
- Debe existir en RENAP, estar habilitado y tener 18 años al inicio de la
  jornada.
- Se le asigna una mesa del municipio de residencia **que devuelve RENAP**, no
  uno que envíe el cliente, y sin superar la capacidad de la mesa.
- Se le notifica por correo el centro y la mesa asignados."

### 7.2 El slice `registervoter`

```
electorado/usecases/registration/registervoter/
   http/
      RegisterVoterEndpoint.java   -> POST /elections/{id}/registration
      RegisterVoterResponse.java
   core/
      RegisterVoterCommand.java    -> (electionId, citizenCui)
      RegisterVoterHandler.java    -> el caso de uso
      RegisterVoterResult.java
```

[Mostrar `RegisterVoterEndpoint`]

"El Endpoint es muy delgado. Exige el rol CITIZEN con `@PreAuthorize`, toma el
CUI del token JWT (no del cuerpo de la petición, para que nadie pueda
empadronar a otra persona), arma el Command, llama al Handler y devuelve 201
Created con el Response. No contiene ninguna regla de negocio."

[Mostrar `RegisterVoterHandler.execute`]

"El Handler orquesta el caso de uso. Fíjense en sus dependencias, porque
**todas son interfaces**:

| Dependencia | Tipo | Quién la implementa |
|---|---|---|
| `ElectionRegistrationPort` | contrato que electorado necesita de gestion | `ElectionRegistrationPortAdapter`, en **gestion** |
| `CitizenRegistry` | puerto hacia RENAP | `RenapCitizenRegistryAdapter` (HTTP con OAuth2) |
| `VoterRegistrationRepository`, `TableSlotRepository` | puertos de salida | adaptadores JPA |
| `EligibilityPolicy` | política de dominio | `CitizenEligibilityPolicy` |
| `NotificationApi` | soporte de plataforma | SMTP / Mailpit |
| `Clock` | tiempo inyectado | permite pruebas deterministas |

Lo más interesante es `ElectionRegistrationPort`. Electorado necesita saber si
la elección está abierta para empadronar, pero **no puede depender de
gestion**, porque gestion ya depende de electorado y se formaría un ciclo.
La solución es una **inversión de dependencias entre módulos**: electorado
define la interfaz que necesita, con un record pequeño
`RegistrationContext(registrationOpen, registrationDeadline, votingStart)`, y
es gestion quien la implementa con un adaptador que traduce su
`ElectionSnapshot`. Así el ciclo desaparece."

"El flujo del Handler es:
1. Consulta el contexto de la elección y valida que el empadronamiento esté
   abierto y que no haya vencido el plazo.
2. Verifica que el ciudadano no esté empadronado ya.
3. Consulta a RENAP mediante el puerto `CitizenRegistry`.
4. Aplica la política de elegibilidad del dominio: que esté habilitado y sea
   mayor de edad.
5. Reserva un lugar en una mesa del municipio de residencia.
6. Guarda el `VoterRegistration`, que es un objeto de dominio.
7. Envía la notificación por correo.

Todo ocurre dentro de una sola transacción con `@Transactional`."

### 7.3 Dominio e infraestructura

[Mostrar `TableSlot` y `CitizenEligibilityPolicy`]

"El dominio es Java puro. `TableSlot` es un record que en su constructor
**protege su invariante**: la capacidad es positiva y la ocupación nunca supera
la capacidad. Si alguien intenta crear un slot inválido, el objeto no se
construye."

[Mostrar `TableSlotRepositoryAdapter.reserve` y `TableSlotJpaRepository`]

"La concurrencia se resuelve en la infraestructura. Si muchos ciudadanos se
empadronan al mismo tiempo en la última plaza de una mesa, la consulta
`findAvailableForUpdate` toma un **bloqueo pesimista** (`PESSIMISTIC_WRITE`,
es decir, un `SELECT ... FOR UPDATE`). Así dos transacciones no pueden ocupar
el mismo lugar. Si no queda espacio, se lanza
`RegistrationCapacityExceededException`, que la API devuelve como Problem
Details. El adaptador convierte la entidad JPA a dominio y viceversa, así que
el Handler nunca ve una entidad JPA."

### 7.4 Integración con RENAP

"`RenapCitizenRegistryAdapter` es el único lugar del sistema que conoce RENAP.
Obtiene un token con client credentials, lo guarda en caché, usa `RestClient`
con tiempos de espera configurables y traduce los errores: un 404 significa
que el ciudadano no existe, y cualquier otro error se convierte en una
`RenapException`. El caso de uso solo ve un `Optional<Citizen>`."

### 7.5 Pruebas del slice

"`RegisterVoterHandlerTest` prueba el caso de uso **sin base de datos ni
RENAP**, con dobles de los puertos. Cubre estos casos:
- Empadrona en una mesa libre y notifica al ciudadano.
- No envía correo si el ciudadano no tiene cuenta.
- Rechaza el empadronamiento si está cerrado o si es duplicado.
- Rechaza a un ciudadano inexistente, deshabilitado o menor de edad.
- Asigna el municipio que validó RENAP.
- Rechaza a un ciudadano sin residencia en RENAP.

Además, `ElectoralConstraintsIntegrationTest` usa Testcontainers con un
PostgreSQL real para probar la **capacidad concurrente**: muchos
empadronamientos simultáneos nunca superan la capacidad de la mesa."

---

## 8. Calidad, pruebas y despliegue (1 min)

"La estrategia de pruebas tiene cuatro niveles:
- **Unitarias** de dominio y de handlers, con dobles de los puertos.
- **API** con MockMvc, que verifican seguridad (401 y 403) y validación.
- **Integración** con Testcontainers y PostgreSQL real, para las restricciones
  críticas: capacidad concurrente, una sola papeleta por ciudadano y unicidad
  de partidos.
- **Arquitectura** con ArchUnit, que verifica módulos, capas y slices.

La cobertura de líneas medida con JaCoCo es del **92 %** en la lógica de negocio (64 % en total), por
encima del 50 % que pide el enunciado. El reporte está versionado en
`docs/jacoco`.

Para el despliegue, hay un Dockerfile multi-stage y un `compose.yaml` que
levanta PostgreSQL, Mailpit, MinIO y la aplicación. La imagen versionada se
publicó en Docker Hub. El contrato de la API está en `docs/openapi.yaml` y en
`requests/` hay archivos `.http` para reproducir el flujo electoral completo
contra RENAP."

[Opcional: demo con `docker compose up` y el flujo de `requests/electoral-flow-integrated.http`]

---

## 9. Resumen y cierre (1 min)

"En resumen:

1. **Analizamos y documentamos primero**: requerimientos, reglas, modelo de
   datos y cinco ADR que justifican cada decisión importante.
2. Elegimos un **monolito modular** con cuatro módulos de negocio (`gestion`,
   `electorado`, `voting` y `results`), sin ciclos, con datos propios por
   módulo y comunicación solo a través de contratos públicos.
3. Dentro de cada módulo aplicamos **Clean Architecture**: dominio puro,
   puertos como interfaces y adaptadores en infraestructura. Así los detalles
   técnicos se pueden cambiar sin tocar el negocio.
4. Organizamos el código con **VSA**: un slice por caso de uso, con
   Command → Handler → Result en el núcleo y REPR en HTTP.
5. Lo vimos en el **empadronamiento**: un endpoint delgado, un handler que
   orquesta puertos, reglas en el dominio, inversión de dependencias para
   evitar el ciclo con gestion, y bloqueo pesimista para la concurrencia.
6. Lo **verificamos** con pruebas en cuatro niveles, ArchUnit para que la
   arquitectura no se degrade y una cobertura del 92 % en la lógica de negocio.
7. Lo **entregamos** en contenedores, con una imagen publicada en Docker Hub.

Gracias. ¿Preguntas?"

---

### Posibles preguntas y respuestas cortas

- **¿Por qué no microservicios?** El costo operativo y la consistencia
  distribuida no se justifican para el alcance. Los límites ya están definidos
  y verificados, así que separar un módulo en un servicio más adelante sería
  posible (ver `08c-segmentacion-para-microservicios.md`).
- **¿Cómo se protege el secreto del voto?** `voting` es dueño de la
  participación y de la papeleta por separado. Se registra *que* el ciudadano
  votó, pero no se vincula con *qué* votó (ver
  `10-consistencia-y-privacidad-voto.md`).
- **¿Qué pasa si RENAP falla?** El adaptador tiene tiempos de espera y
  traduce el error a `RenapException`, que la API devuelve como Problem Details
  sin dejar datos a medias, porque la operación es transaccional.
- **¿Cuál es el costo de esta arquitectura?** Hay más código de mapeo y más
  indirección, y requiere disciplina. Lo mitigamos con una estructura uniforme
  y con ArchUnit.
