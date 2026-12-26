> README del Proyecto 1 (monolito, rama `main`), conservado como referencia. Los comandos de Compose y scripts
> que menciona ya no están en esta rama: el sistema actual se describe en el `README.md` de la raíz.

# Tribunal Supremo Electoral - Backend

Monolito modular en Java 25 y Spring Boot 4 para la gestion electoral.

## Requisitos

- Java 25
- Docker y Docker Compose
- Maven Wrapper incluido

## Arranque local

```bash
cd GT
cp .env.example .env
docker compose up --build
```

Compose activa el perfil `demo`; la API queda disponible en
`http://localhost:8080/api/v1`. Si ejecutas el backend fuera de Compose, el
perfil predeterminado es `prod`. Swagger UI está en
`http://localhost:8080/api/v1/swagger-ui/index.html`.

Para datos demo:

```bash
cd GT
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

Para probar el sistema real (perfil `prod`, base vacía y RENAP) con la colección `.http`:

```bash
cd GT
./scripts/entorno-prueba.sh iniciar
./scripts/entorno-prueba.sh probar
```

## Servicios

- PostgreSQL: `5432`
- Mailpit SMTP/UI: `1025` / `http://localhost:8025`
- MinIO: `9000` / `http://localhost:9001`
- API: `8080`
- Los archivos se guardan en MinIO (`electoral-files`); puedes usar
  `FILES_STORAGE_TYPE=local` solo para pruebas locales aisladas.
- Compose usa una etiqueta fija de MinIO en Quay. Configura `MINIO_IMAGE` en
  `.env` si tu entorno necesita otro registro o una imagen local.
- Compose etiqueta la API como `tse-backend:local` por defecto. Para preparar
  una publicación, configura `APP_IMAGE` en `.env` con el nombre y la versión
  de tu repositorio de Docker Hub, inicia sesión con `docker login` y ejecuta:

  ```bash
  docker compose build app
  docker compose push app
  ```

  Para probar esa imagen desde otro clon, usa el mismo valor de `APP_IMAGE` y
  ejecuta `docker compose pull app` y `docker compose up -d --no-build`.

### Imagen publicada en Docker Hub

La imagen versionada es `gerardotax/tse-backend:1.0.0` (también `latest`):
<https://hub.docker.com/r/gerardotax/tse-backend>. No contiene secretos; toda
la configuración llega por variables de entorno y corre con un usuario sin
privilegios. Para arrancar el sistema desde ella sin compilar:

```bash
cd GT
cp .env.example .env   # completa RENAP, contraseñas y JWT_SECRET
APP_IMAGE=gerardotax/tse-backend:1.0.0 docker compose pull app
APP_IMAGE=gerardotax/tse-backend:1.0.0 docker compose up -d --no-build
```

Para publicar una versión nueva:

```bash
cd GT
V=1.0.1
docker build --build-arg VERSION=$V --build-arg REVISION=$(git rev-parse --short HEAD) \
  -t gerardotax/tse-backend:$V -t gerardotax/tse-backend:latest .
docker push gerardotax/tse-backend:$V && docker push gerardotax/tse-backend:latest
```

## Verificacion

```bash
cd GT
./mvnw verify
```

El reporte de cobertura queda en `GT/target/site/jacoco/index.html`.

## Documentacion

- Arquitectura: `GT/docs/architecture.md`
- Modelo C4: `GT/docs/c4.md`
- Diagrama de tablas: `GT/docs/diagrama-tablas.md`
- ADR: `GT/docs/adr.md`
- Contrato OpenAPI: `GT/docs/openapi.yaml` (generado desde la aplicación)
- Reporte de cobertura JaCoCo: `GT/docs/jacoco/index.html` (se regenera con `./mvnw verify` en `GT/target/site/jacoco/`)
- Plan del proyecto: `GT/docs/proyecto1-docs/13-plan-de-implementacion.md`
- Plan de cierre de requisitos: `GT/docs/proyecto1-docs/17-plan-cumplimiento-enunciado.md`
- Enunciado y control de requerimientos: `GT/docs/enunciado_proyecto_1_software_avanzado.md`, `GT/docs/CHECKLIST-REQUERIMIENTOS.md`

## Flujo de peticiones

La colección para JetBrains HTTP Client está en `GT/requests/electoral-flow.http`.
La guía con los pasos, respuestas esperadas y resultados observados está en
`GT/requests/README.md`.
Para usarla, copia `GT/requests/http-client.env.json.example` como
`GT/requests/http-client.private.env.json`, configura las credenciales locales,
el CUI de prueba reconocido por RENAP y los UUID devueltos al cargar archivos.
Selecciona el entorno `private` en el IDE. No agregues credenciales ni tokens al
repositorio.

El orden de la colección sigue registro e inicio de sesión, configuración de
elección, centros y mesas, partidos y candidaturas, empadronamiento, votación y
publicación. Las transiciones de estado requieren que las fechas de la elección
hayan llegado a sus límites. Para cargar archivos, usa el token ciudadano desde
Swagger UI y copia sus UUID al entorno privado.

Con el perfil `demo`, las cuentas precargadas usan `Demo-Password-2026!`:
`admin`, `reviewer` y ciudadanos `2000000000001` a `2000000000050`. El CUI
debe coincidir con el valor registrado en la base de datos de demostración.

Los resultados definitivos responden en JSON o PDF según el encabezado
`Accept`: `application/json` o `application/pdf`.
