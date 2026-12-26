# Tribunal Supremo Electoral: sistema electoral en microservicios

Backend para inscribir partidos y candidaturas, empadronar ciudadanos, votar y publicar resultados. Es la migración a servicios del monolito modular del Proyecto 1 (rama `main`). Java 25, Spring Boot 4.2 y Spring Cloud 2026.0.

| Módulo | Responsabilidad | Base de datos | Puerto local |
|---|---|---|---|
| `gateway/` | Única entrada pública: rutas, validación del token | — | **8080** |
| `eureka-server/` | Registro de servicios | — | 8761 |
| `GT/` (monolito) | Cuentas, RENAP, elecciones, centros y mesas (cupo), partidos, candidaturas, archivos | `monolito` | 8081 |
| `empadronamiento-service/` | Padrón y SAGA de empadronamiento | `empadronamiento` | 8082 |
| `votacion-service/` | Papeleta, voto, escrutinio, resultados | `votacion` | 8083 |
| `notificaciones-service/` | Avisos por correo a partir de eventos | `notificaciones` | 8084 |

Los servicios se comunican por eventos (RabbitMQ) y por HTTP resuelto con Eureka. Solo el Gateway se publica en la red; los demás puertos escuchan en `127.0.0.1` y sirven para comprobar que cada servicio valida por sí mismo.

## Arranque

Requisitos: Docker con Compose y unos 4 GB de memoria libre.

```bash
./scripts/crear-env.sh                        # genera .env con secretos aleatorios
docker compose up --build --detach --wait     # construye y espera a que todo esté sano
```

La API queda en `http://localhost:8080/api/v1`. Paneles, solo desde este equipo:

- Eureka: <http://localhost:8761>
- RabbitMQ: <http://localhost:15672> (usuario y contraseña en `.env`)
- Mailpit, los correos enviados: <http://localhost:8025>
- Swagger UI de cada servicio, en el perfil `demo`: `http://localhost:<puerto>/api/v1/swagger-ui/index.html`

Para empezar de cero, borrando **todos** los datos de este entorno: `docker compose down --volumes`.

### Perfiles

- **`demo`** (por defecto): datos ficticios, RENAP simulado y reloj de prueba. Las cuentas usan `Demo-Password-2026!`: `admin`, `reviewer` y los ciudadanos `2000000000001` a `2000000000050`.
- **`prod`**: base vacía y RENAP real. En `.env` ponga `PERFIL=prod` y complete `RENAP_CLIENT_ID` y `RENAP_CLIENT_SECRET`.

Con el perfil `demo` puede usar RENAP real si define `RENAP_MODE=real` y las credenciales. Estos CUI provocan casos concretos en la simulación:

| CUI | Efecto |
|---|---|
| `2000000000099` | Falla después de reservar: la SAGA se compensa |
| `2000000000098` | RENAP responde 503: abre el circuito |
| `2000000000091` / `2000000000090` | Menor de edad / inhabilitado |
| `2000000000036` a `2000000000050` | Municipio 0201, cuya única mesa tiene dos lugares |

## Colección de peticiones

Está en `requests/`, un archivo por flujo, con casos negativos y comprobaciones. Con el sistema recién sembrado:

```bash
./scripts/probar.sh                       # todos, en orden (unos 2 minutos)
./scripts/probar.sh 04-seguridad.http     # solo uno
```

También se abre con el cliente HTTP de IntelliJ, entorno `demo`. Los flujos 01, 05 y 06 cambian los datos y deben ejecutarse en ese orden.

## Desarrollo

```bash
./scripts/verificar.sh                                # pruebas y cobertura de todos los módulos
cd votacion-service && ./mvnw verify                  # un solo módulo
./scripts/exportar-openapi.sh                         # contratos, con el sistema en marcha
```

Las pruebas de integración usan Testcontainers, así que necesitan Docker. La plataforma común (mensajería, seguridad, trazas) se mantiene en el monolito y se copia con `scripts/copiar-plataforma.py`; el [ADR-01](docs/adr/01-extraccion-de-servicios.md) explica por qué.

## Imágenes

Se etiquetan `gerardotax/tse-<servicio>:<versión>`; `IMAGE_PREFIX` y `VERSION` en `.env` permiten cambiarlas.

```bash
./scripts/imagenes.sh construir 2.0.0
./scripts/imagenes.sh publicar 2.0.0      # requiere docker login
docker compose pull && docker compose up --detach --wait --no-build   # arrancar sin compilar
```

## Migrar los datos del Proyecto 1

`scripts/migrar-datos-p1.sh` reparte un respaldo del monolito entre las cuatro bases. Los pasos están al inicio del script.

## Documentación

- [Manual técnico](docs/manual-tecnico.md): arquitectura C4, SAGA, eventos, datos, seguridad, privacidad del voto y resiliencia
- [Plan de migración](docs/plan-migracion.md): fases, requisitos y riesgos
- [Decisiones de arquitectura](docs/adr/)
- [Contratos OpenAPI](docs/openapi/), incluidos los endpoints internos
- [Evidencias](docs/evidencias/)
- Proyecto 1: [README original](GT/docs/README-proyecto1.md) y `GT/docs/`
