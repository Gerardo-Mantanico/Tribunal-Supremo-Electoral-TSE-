# 07 · Arquitectura: monolito modular + VSA + Clean Architecture

La organización de paquetes adapta el patrón de
[`../docs/architecture.md`](../docs/architecture.md) al dominio electoral. Se
adopta la estructura de módulos, `core`, slices, puertos y `composition`; no se
trasladan sus módulos, entidades bancarias, ejemplos ni versiones tecnológicas.

## 7.1 Cómo conviven los tres enfoques

| Enfoque | Dónde aplica | Qué resuelve |
|---|---|---|
| **Monolito modular** | Nivel del sistema | Cuatro módulos de negocio con API pública y dependencias acíclicas |
| **DDD táctico** | Dentro de cada módulo | Agregados, value objects, invariantes y lenguaje por capacidad |
| **Clean Architecture + puertos y adaptadores** | Dentro de cada módulo | Dominio y casos de uso en el núcleo; HTTP, persistencia e integraciones en los bordes |
| **VSA (Vertical Slice)** | Dentro de cada módulo y capacidad | Cada operación se organiza en `usecases/<capacidad>/<caso>` |
| **Command / Query** | Núcleo de cada slice | Distingue operaciones que cambian estado de las que solo consultan |
| **REPR** | Adaptador HTTP de cada slice | Request → Endpoint → Response; el Endpoint invoca un UseCase |

Regla práctica: el dominio y los puertos compartidos viven en el módulo; los
Commands/Queries, UseCases, Resultados y puertos exclusivos viven en su slice.
Cada módulo publica contratos para otros módulos únicamente desde
`core/moduleapi`.

## 7.2 Estructura de paquetes

```
src/main/java/TSE/GT/
├── ElectoralApplication.java
├── gestion/                         # elecciones, centros, partidos y candidaturas
│   ├── domain/                      # reglas/agregados por capacidad
│   │   ├── elections/
│   │   ├── venues/
│   │   ├── parties/
│   │   ├── candidacies/
│   │   └── review/
│   ├── core/
│   │   ├── moduleapi/               # contratos publicados a otros módulos
│   │   ├── port/out/                # puertos compartidos por varios slices
│   │   ├── readmodel/
│   │   └── event/
│   ├── usecases/
│   │   ├── elections/<caso>/{core,http}/
│   │   ├── venues/<caso>/{core,http}/
│   │   ├── parties/<caso>/{core,http}/
│   │   └── candidacies/<caso>/{core,http}/
│   └── infrastructure/              # persistencia y adaptadores por capacidad
├── electorado/                      # identidad, RENAP y empadronamiento
│   ├── domain/{identity,renap,registration}/
│   ├── core/{moduleapi,port/out,readmodel,event}/
│   ├── usecases/<capacidad>/<caso>/{core,http}/
│   └── infrastructure/
├── voting/                          # participación, papeletas y selecciones
│   ├── domain/
│   ├── core/{moduleapi,port/out,readmodel,event}/
│   ├── usecases/<caso>/{core,http}/
│   └── infrastructure/
├── results/                         # escrutinio y publicación
│   ├── domain/
│   ├── core/{moduleapi,port/out,readmodel,event}/
│   ├── usecases/<caso>/{core,http}/
│   └── infrastructure/
├── composition/                     # consultas que combinan módulos
│   └── <consulta>/{core,http}/
├── platform/                        # soporte técnico, no módulo de negocio
│   ├── files/
│   ├── notifications/
│   └── shared/
└── configuration/                   # composition root y configuración Spring
```

Las capacidades (`elections`, `identity`, etc.) son agrupaciones internas, no
módulos adicionales. El dominio se agrupa bajo `<modulo>/domain`; los slices
usan el patrón `<modulo>/usecases/<capacidad>/<caso>/{core,http}`. Los puertos
de salida compartidos viven en `<modulo>/core/port/out`; los exclusivos de un
caso de uso quedan en el `core` de ese slice. El único contrato consumible
desde otro módulo vive en `<modulo>/core/moduleapi`.

`composition` puede combinar contratos públicos para consultas que necesitan
datos de varios módulos; los módulos no dependen de `composition`. `platform`
es soporte técnico transversal y no se cuenta entre los cuatro módulos de
negocio.

### Reglas de dependencia

1. `domain` no importa Spring, JPA ni nada de `usecases`, `http` o `infrastructure`.
2. `usecases/*/core` depende del dominio, sus puertos y `core/moduleapi` de otros módulos; nunca de HTTP ni de infraestructura.
3. `usecases/*/http` traduce HTTP a Commands/Queries y Results; no contiene reglas de negocio ni accede a repositorios.
4. `infrastructure` implementa los puertos definidos por el dominio o los casos de uso.
5. Un slice no invoca directamente otro slice. La colaboración entre módulos usa `core/moduleapi`; consultas combinadas pueden vivir en `composition`.
6. Otros módulos solo importan `gestion.core.moduleapi`, `electorado.core.moduleapi`, `voting.core.moduleapi` o `results.core.moduleapi`.
7. Para evitar el ciclo `gestion` ↔ `electorado`, `electorado` define los puertos de estado de elección/snapshot que necesita `registration`; adaptadores en `gestion` los implementan. La dependencia de compilación sigue apuntando desde `gestion` hacia `electorado`.

> **Persistencia:** en el modelo objetivo, las entidades JPA y sus mappers viven en `infrastructure/persistence`, separados de los agregados de dominio. El mapper traduce datos; no contiene reglas de negocio.

## 7.3 Anatomía de un slice (REPR)

```java
// Request
public record RegisterPartyRequest(
    @NotBlank @Size(max = 100) String name,
    @NotBlank @Size(max = 10)  String acronym,
    @Pattern(regexp = "\\d{8}") String phone) {}

// Endpoint HTTP (adaptador de entrada)
@RestController
class RegisterPartyEndpoint {
  private final RegisterPartyUseCase useCase;
  @PostMapping(path = "/api/elections/{code}/parties", consumes = MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize("hasRole('CITIZEN')")
  ResponseEntity<RegisterPartyResponse> handle(@PathVariable String code,
        @Valid @RequestPart("data") RegisterPartyRequest req,
        @RequestPart("logo") MultipartFile logo,
        @RequestPart("document") MultipartFile doc,
        @AuthenticationPrincipal AuthUser user) { ... }
}

// UseCase (núcleo de aplicación)
@Service
class RegisterPartyUseCase {
  @Transactional
  RegisterPartyResult execute(RegisterPartyCommand cmd) {
    var election = elections.requireOpenForParties(cmd.electionCode(), clock.now());
    var party = Party.register(...);   // invariantes en el dominio
    repository.save(party);            // UNIQUE en BD como red de seguridad
    events.publish(new PartySubmitted(...));
    return ...;
  }
}
```

En un slice de consulta, el Endpoint construye una `Query` y el UseCase devuelve
un modelo de lectura. Una Query no modifica estado. `Command` y `Query` no
contienen tipos HTTP, Spring Data ni entidades JPA.

## 7.4 Transacciones y consistencia

- **Un caso de uso = una transacción** local (`@Transactional` en el UseCase).
- Llamadas entre módulos dentro de un UseCase **participan en la misma transacción** (misma BD). Esto es lo que permite que "ocupar mesa + registrar padrón" sea atómico (UC-21).
- Efectos secundarios (correo) se disparan **después del commit** para que un fallo no revierta el trámite.
- Subida de archivos: se hace **antes** de la transacción de BD (o se compensa si la BD falla) → ver ADR-003 / `09`.
- Concurrencia: **restricciones de BD** + `UPDATE` condicional atómico; no `synchronized` ni locks en memoria.

## 7.5 Seguridad transversal

- Filtro JWT → `SecurityContext` con `AuthUser(cui|username, roles)`.
- `@PreAuthorize` por rol en el endpoint + verificación **por recurso** en el UseCase (p. ej. "el partido pertenece al representante autenticado").
- 401: sin token/inválido. 403: autenticado sin permiso.
- Endpoints públicos listados explícitamente en `SecurityConfig` (`/api/public/**`, `/swagger-ui/**`, `/v3/api-docs/**`, `/api/auth/**`).

## 7.6 Manejo de errores (Problem Details)

| Excepción de dominio | HTTP | `type` sugerido |
|---|---|---|
| `ValidationException` (Bean Validation) | 400 | `/problems/validation` |
| `BusinessRuleViolation` | 422 | `/problems/business-rule` |
| `ConflictException` (único, estado inválido, ya votó) | 409 | `/problems/conflict` |
| `NotFoundException` | 404 | `/problems/not-found` |
| `ForbiddenException` | 403 | `/problems/forbidden` |
| `RenapUnavailableException` | 503 (o 502/504) | `/problems/renap-unavailable` |
| `FileRejectedException` | 413 / 415 | `/problems/file-rejected` |

## 7.7 Configuración por ambiente

- `application.yml` base + `application-dev.yml`, `application-demo.yml`, `application-prod.yml`.
- Todo secreto vía variables de entorno (`${RENAP_API_KEY}`), `.env.example` versionado, `.env` en `.gitignore`.
- Perfil `demo` añade `classpath:db/demo` a `spring.flyway.locations`.

## 7.8 Docker

- **Dockerfile** multi-stage (build con Maven Wrapper → runtime JRE slim, usuario no root).
- **docker-compose.yml**: `app`, `postgres`, `minio` (+ `minio-init` para crear buckets), `mailpit`. Red interna, volúmenes nombrados para Postgres y MinIO.
- Publicar `usuario/electoral-backend:1.0.0` en Docker Hub; segundo compose (`docker-compose.hub.yml`) que usa la imagen publicada.

## 7.9 Tecnologías sugeridas

| Necesidad | Elección sugerida |
|---|---|
| Web/REST | Spring MVC + springdoc-openapi |
| Persistencia | Spring Data JPA + Hibernate, Flyway |
| Seguridad | Spring Security + jjwt o `spring-security-oauth2-resource-server` (JWT HMAC) |
| HTTP RENAP | `RestClient` con timeouts (connect/read) configurables; opcional Resilience4j (circuit breaker) |
| Correo | `spring-boot-starter-mail` (SMTP) hacia Mailpit |
| Archivos | AWS SDK v2 S3 (`S3Client`, `S3Presigner`) hacia MinIO |
| PDF | OpenPDF (o Apache PDFBox) |
| Pruebas | JUnit 5, Mockito, AssertJ, MockMvc, Testcontainers (PostgreSQL), JaCoCo, ArchUnit |
