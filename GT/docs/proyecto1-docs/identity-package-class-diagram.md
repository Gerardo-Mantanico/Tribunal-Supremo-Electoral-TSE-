# Diagrama de paquetes actual: identidad dentro de `electorado`

`identity` y `renap` son capacidades internas de `electorado`, no módulos de
negocio independientes. La API que otros módulos pueden consumir se publica en
`electorado.api` en la estructura actual. Este diagrama registra el punto de
partida; la estructura objetivo publica esos contratos en
`electorado.core.moduleapi` y organiza cada slice bajo
`electorado.usecases/<capacidad>/<caso>/{core,http}`. Ver
[`07-arquitectura.md`](07-arquitectura.md).

```text
TSE.GT/
├── electorado/                               # Módulo de negocio
│   ├── api/                                  # Contratos públicos
│   │   ├── IdentityQueryApi.java
│   │   ├── CitizenRegistry.java
│   │   └── TerritoryCatalog.java
│   ├── identity/                             # Capacidad interna
│   │   ├── domain/
│   │   │   ├── Account.java                 # Agregado de cuenta
│   │   │   ├── Role.java                    # ADMIN, REVIEWER, CITIZEN
│   │   │   ├── AccountRepository.java       # Puerto de persistencia
│   │   │   ├── PasswordHasher.java          # Puerto de hash
│   │   │   └── TokenIssuer.java             # Puerto JWT
│   │   ├── features/
│   │   │   ├── registeraccount/             # Registro de ciudadano
│   │   │   ├── login/                       # Inicio de sesión
│   │   │   └── seedstaff/                   # Precarga de personal
│   │   └── infrastructure/
│   │       ├── persistence/                 # Adaptadores PostgreSQL/JPA
│   │       └── security/                    # BCrypt y emisión JWT
│   └── renap/                               # Capacidad interna
│       ├── domain/                          # Ciudadano y catálogo territorial
│       └── infrastructure/                  # Adaptador HTTP de RENAP
└── platform/
    └── shared/                              # Seguridad y soporte transversal
```

## Límites y dependencias

- Los casos de uso viven en features autocontenidas; no se llaman entre sí.
- El dominio de `identity` no importa Spring, JPA ni infraestructura.
- Los demás módulos solo importan contratos publicados por `electorado.api`;
  nunca clases internas de `identity` o `renap`.
- La capacidad `identity` usa `CitizenRegistry` de `electorado.renap`; ambas
  capacidades pertenecen al mismo módulo.
- `platform.shared` contiene infraestructura transversal y no es módulo de
  negocio adicional.

La estructura detallada de endpoints y adaptadores está en
[`diagrams/identity-package.md`](diagrams/identity-package.md).
