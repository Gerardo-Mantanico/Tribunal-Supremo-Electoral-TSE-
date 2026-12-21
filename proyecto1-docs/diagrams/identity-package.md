# Diagrama de paquetes actual: `identity` dentro de `electorado`

Este diagrama detalla la capacidad `identity` del módulo de negocio
`electorado`; no representa un módulo adicional. `electorado` agrupa identidad,
RENAP y empadronamiento. El diagrama muestra la estructura interna de cuentas,
inicio de sesión y precarga de las cuentas administrativas y de revisión.
Representa la ubicación actual antes de la reorganización. La estructura
objetivo está en [`07-arquitectura.md`](../07-arquitectura.md); por ejemplo,
`identity.features.registeraccount` se trasladará a
`electorado.usecases.identity.registeraccount.{core,http}` y los contratos
externos a `electorado.core.moduleapi`.

## Estructura de paquetes

```text
TSE.GT
├── platform
│   └── shared
│       ├── security
│       ├── web
│       └── kernel
└── electorado
    ├── api                         # API pública del módulo
    ├── renap                       # Capacidad hermana
    └── identity                    # Capacidad detallada abajo
        ├── domain
        ├── features
        └── infrastructure
```

La capacidad `identity` contiene internamente:

```text
identity
    ├── api
    │   └── IdentityQueryApi.java
    ├── domain
    │   ├── Account.java
    │   ├── Role.java
    │   ├── AccountRepository.java
    │   ├── PasswordHasher.java
    │   └── TokenIssuer.java
    ├── features
    │   ├── registeraccount
    │   │   ├── RegisterAccountEndpoint.java
    │   │   ├── RegisterAccountRequest.java
    │   │   ├── RegisterAccountResponse.java
    │   │   └── RegisterAccountHandler.java
    │   ├── login
    │   │   ├── LoginEndpoint.java
    │   │   ├── LoginRequest.java
    │   │   ├── LoginResponse.java
    │   │   └── LoginHandler.java
    │   └── seedstaff
    │       └── SeedStaffRunner.java
    └── infrastructure
        ├── persistence
        │   ├── AccountJpaEntity.java
        │   ├── AccountJpaRepository.java
        │   └── AccountRepositoryAdapter.java
        ├── security
        │   ├── BCryptPasswordHasher.java
        │   └── JwtTokenIssuer.java
        └── IdentityQueryApiImpl.java
```

## Dependencias internas

```mermaid
flowchart LR
    subgraph platform["platform"]
        security["platform.shared.security"]
        web["platform.shared.web"]
        kernel["platform.shared.kernel"]
    end

    subgraph electorado["electorado"]
        subgraph identity["identity (capacidad interna)"]
            api["electorado.api"]
            domain["identity.domain"]

            subgraph features["identity.features"]
                register["registeraccount"]
                login["login"]
                seed["seedstaff"]
            end

            infra["identity.infrastructure"]
            persistence["infrastructure.persistence"]
            infraSecurity["infrastructure.security"]
        end
        renap["renap.CitizenRegistry (capacidad hermana)"]
    end

    register --> domain
    login --> domain
    seed --> domain
    register --> api
    register --> renap
    login --> api
    features --> security
    features --> web
    domain --> kernel
    infra --> domain
    persistence --> domain
    infraSecurity --> domain
    infra --> api
```

## Responsabilidad de cada paquete

| Paquete | Responsabilidad |
|---|---|
| `identity.api` | Sección interna de `electorado.api`; expone contratos/DTOs necesarios a otros módulos. |
| `identity.domain` | Contiene las reglas de cuenta, roles y puertos de salida. No depende de Spring ni JPA. |
| `identity.features.registeraccount` | Valida el CUI con RENAP y registra una cuenta ciudadana. |
| `identity.features.login` | Comprueba las credenciales y genera el token JWT. |
| `identity.features.seedstaff` | Carga al iniciar las cuentas de administrador y revisor. |
| `identity.infrastructure.persistence` | Persiste `identity.account` mediante JPA. |
| `identity.infrastructure.security` | Implementa hashing de contraseñas y emisión de tokens. |
| `platform.shared.security` | Proporciona la configuración transversal de autenticación y el usuario actual. |

## Reglas del módulo

- Otros módulos solo pueden importar `electorado.api`, no los paquetes internos `identity` o `renap`.
- Los slices no se importan entre sí.
- `identity.domain` no importa Spring, JPA ni infraestructura.
- `identity.infrastructure` implementa los puertos definidos por `identity.domain`.
- La capacidad `identity` persiste `identity.account`; el módulo `electorado` también es dueño de los esquemas de sus capacidades `renap` y `registration`.
- La validación del ciudadano se realiza mediante `electorado.renap.CitizenRegistry`, una capacidad interna del mismo módulo.

## Tablas utilizadas

```text
identity.account
```

La tabla garantiza una cuenta por CUI mediante la restricción `UNIQUE` y
almacena únicamente el hash de la contraseña.

## Endpoints de la capacidad `identity`

Con la configuración actual de la API, las rutas públicas serán:

```text
POST /api/v1/auth/register
POST /api/v1/auth/login
```

La precarga de personal se ejecuta mediante `ApplicationRunner` y no expone un
endpoint HTTP.
