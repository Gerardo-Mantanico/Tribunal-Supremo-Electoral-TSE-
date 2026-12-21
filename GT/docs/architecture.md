# Arquitectura del sistema electoral

El proyecto es un monolito modular en Java 25 y Spring Boot 4.

## Modulos

- `gestion`: elecciones, sedes, partidos, candidaturas y revisiones.
- `electorado`: identidad, RENAP y empadronamiento.
- `voting`: papeleta y emisión de votos.
- `results`: escrutinio, participación y publicación.
- `platform`: archivos, notificaciones y soporte transversal.
- `composition`: consultas que combinan módulos.
- `configuration`: configuración de Spring y Flyway.

Cada módulo mantiene su dominio, casos de uso, infraestructura y contratos
publicados en `core/moduleapi`. Los puertos compartidos quedan en
`core/port/out`.

## Dependencias

```text
gestion -> electorado
voting -> gestion, electorado
results -> gestion, electorado, voting
composition -> core/moduleapi
platform -> adaptadores técnicos
```

Las dependencias se verifican con ArchUnit. Los consumidores externos no
importan `domain`, `usecases`, `infrastructure` ni entidades JPA de otro módulo.

## Persistencia

Cada capacidad usa esquemas internos Flyway y PostgreSQL. Los identificadores
entre módulos se transportan sin relaciones JPA entre agregados.

## Integraciones

- RENAP: adaptador HTTP con tiempos configurables y Mapping de errores.
- Correo: SMTP/Mailpit con bitácora de notificaciones.
- Archivos: adaptador MinIO/S3 con autorización de descargas en la API.
