# Guía de uso del sistema GT

Esta guía está dirigida a integrantes del equipo que necesitan ejecutar el
backend, revisar su API y entender el flujo electoral implementado. No sustituye
el contrato OpenAPI ni la documentación de reglas de negocio.

## Arquitectura general

El modelo arquitectónico objetivo es un monolito modular Spring Boot. Cada
módulo mantiene una API pública y dependencias acíclicas. Los cuatro módulos de negocio son
`gestion`, `electorado`, `voting` y `results`. Los paquetes de capacidades
(`identity`, `renap`, `elections`, etc.) se organizan dentro de esos módulos;
no son módulos adicionales. `files`, `notifications` y `shared` son soporte
técnico bajo `platform`. La base conserva esquemas internos por capacidad,
agrupados por su módulo dueño.

El flujo principal es:

1. `electorado.identity` registra la cuenta y autentica al ciudadano; `electorado.renap` valida sus datos y el catálogo territorial.
2. `gestion` administra la elección, los centros/mesas, los partidos, las candidaturas y las revisiones.
3. `electorado.registration` empadrona al ciudadano y asigna su mesa usando el estado de elección y el snapshot que provee `gestion` mediante puertos.
4. `voting` valida la papeleta y registra el voto sin vincular identidad y selecciones.
5. `results` calcula y publica resultados.
6. `platform.notifications` y `platform.files` soportan notificaciones y documentos sin contener reglas electorales.

## Requisitos

Antes de iniciar el backend, asegúrate de tener:

- Java 25 o una versión compatible con el `pom.xml`.
- Docker y Docker Compose.
- Las credenciales de RENAP en `GT/.env`.

El archivo `.env` no se versiona. Si necesitas crear uno nuevo, copia
`GT/.env.example` y reemplaza sus valores.

## Inicia el sistema

1. Abre una terminal en `GT`.
2. Carga las variables de entorno:

```bash
set -a
source .env
set +a
```

3. Inicia la aplicación:

```bash
./mvnw spring-boot:run
```

Spring Boot inicia PostgreSQL mediante `compose.yaml` si el servicio todavía no
está activo. La aplicación usa PostgreSQL en `localhost:5432` con la base de
datos `mydatabase`.

4. Confirma que el log incluya:

```text
Tomcat started on port 8080 with context path '/api/v1'
Started GtApplication
```

## Abre Swagger

Con la aplicación activa, abre:

```text
http://localhost:8080/api/v1/swagger-ui/index.html
```

El contrato OpenAPI está disponible en:

```text
http://localhost:8080/api/v1/v3/api-docs
```

Usa Swagger para consultar los cuerpos JSON y parámetros disponibles. En el
ambiente de desarrollo, Swagger y los endpoints `/auth/**` están habilitados sin
autenticación. Los demás endpoints requieren autenticación.

## Registra una cuenta

El endpoint de registro es:

```text
POST http://localhost:8080/api/v1/auth/register
```

Envía un CUI de 13 dígitos, un correo y una contraseña:

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H 'Content-Type: application/json' \
  -d '{
    "cui": "2456789010901",
    "email": "ciudadano@example.com",
    "password": "Password123!"
  }'
```

Durante este proceso, la capacidad `identity` de `electorado` consulta RENAP. La aplicación obtiene
un token OAuth2 con `client_credentials`, solicita los scopes
`territories:read citizens:read` y reutiliza el token hasta 60 segundos antes de
su vencimiento.

## Inicia sesión

El endpoint de autenticación es:

```text
POST http://localhost:8080/api/v1/auth/login
```

Envía el correo y la contraseña registrados:

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H 'Content-Type: application/json' \
  -d '{
    "email": "ciudadano@example.com",
    "password": "Password123!"
  }'
```

La respuesta contiene el token emitido por `electorado.identity`. Guárdalo para las
solicitudes protegidas:

```http
Authorization: Bearer ACCESS_TOKEN
```

## Flujo electoral

El flujo funcional esperado es el siguiente:

1. Un administrador crea una elección.
2. El administrador configura fechas y abre la elección.
3. El administrador crea centros y mesas.
4. Un representante registra un partido y sus documentos.
5. El representante registra las candidaturas.
6. Un revisor aprueba o rechaza partidos y candidaturas.
7. El ciudadano se registra en la elección.
8. El sistema asigna el municipio, centro y mesa del ciudadano.
9. El ciudadano consulta su papeleta.
10. El ciudadano envía una selección por cada posición.
11. El sistema valida que cada candidatura pertenezca a la papeleta y registra el voto.
12. El administrador cierra la elección y publica resultados preliminares o finales.

Las rutas disponibles y sus roles están listadas en
`proyecto1-docs/11-api-endpoints.md`. La forma exacta de cada solicitud está
disponible en Swagger.

## Integración con RENAP

El contrato local del servicio está en:

```text
proyecto1-docs/renap-openapi (1).yaml
```

Usa ese archivo para consultar las rutas, esquemas, scopes y respuestas de
error del servicio. La documentación remota también está disponible en
[Swagger UI de RENAP](https://citizen-registry-api.leohasa.com/renap/api/swagger-ui.html)
y en el [contrato OpenAPI remoto](https://citizen-registry-api.leohasa.com/renap/api/docs/renap-openapi.yaml).

La aplicación usa estas variables:

| Variable | Propósito |
|---|---|
| `RENAP_BASE_URL` | URL base de los endpoints de ciudadanos. |
| `RENAP_TOKEN_URL` | Endpoint OAuth2 para obtener tokens. |
| `RENAP_CLIENT_ID` | Identificador del cliente. |
| `RENAP_CLIENT_SECRET` | Secreto del cliente. |
| `RENAP_SCOPE` | Scopes solicitados al obtener el token. |

La URL externa de RENAP es:

```text
https://citizen-registry-api.leohasa.com/renap/api
```

Para comprobar directamente las credenciales, solicita un token:

```bash
set -a
source .env
set +a

curl -sS -u "$RENAP_CLIENT_ID:$RENAP_CLIENT_SECRET" \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode grant_type=client_credentials \
  --data-urlencode "scope=$RENAP_SCOPE" \
  "$RENAP_TOKEN_URL"
```

Los CUI `9999999990001`, `9999999990002` y `9999999990003` son casos de prueba
para respuestas `503`, `500` y `503` con demora, respectivamente.

### Operaciones integradas

El adaptador actual consume `GET /v1/citizens/{cui}` para validar ciudadanos
durante el registro de cuentas. Esta operación requiere el scope
`citizens:read`.

El contrato también define:

- `GET /v1/departments` y `GET /v1/municipalities` para catálogos territoriales.
- `QUERY /v1/citizens` para búsquedas paginadas.

Estas operaciones forman parte del contrato externo, pero deben verificarse en
Swagger antes de usarlas desde un nuevo caso de uso. No envíes una solicitud
`QUERY` como `POST`: el servicio exige el método HTTP `QUERY` y un cuerpo JSON.

## Verifica el sistema

Ejecuta la prueba de contexto con PostgreSQL disponible:

```bash
./mvnw test
```

También puedes compilar sin ejecutar pruebas:

```bash
./mvnw -DskipTests package
```

Una validación correcta debe mostrar:

```text
BUILD SUCCESS
```

## Problemas frecuentes

### Swagger devuelve `401`

Confirma que la aplicación se haya reiniciado después de cambiar la
configuración de seguridad y que uses la URL completa con `/api/v1`.

### RENAP devuelve `403`

Confirma que `RENAP_SCOPE` incluya exactamente:

```text
territories:read citizens:read
```

### RENAP devuelve `401`

Confirma que `RENAP_CLIENT_ID` y `RENAP_CLIENT_SECRET` estén cargados en la
terminal desde `.env`.

### La aplicación no conecta a PostgreSQL

Confirma que el contenedor esté activo:

```bash
docker compose ps
```

Si no está activo, inicia el servicio:

```bash
docker compose up -d postgres
```

## Estado actual

La aplicación ya inicia, valida las migraciones y expone Swagger. El código
conserva actualmente los paquetes con los nombres de capacidades; la
reorganización a `domain`, `core`, `usecases` e `infrastructure` no se ha
ejecutado. Esta actualización modifica solo la documentación y registra una
ruta futura por fases en `13-plan-de-implementacion.md`. Antes de una
demostración completa, valida cada flujo de negocio con datos de prueba en el
ambiente local.
