# Probar el flujo electoral

Esta guía está dirigida al equipo que ejecuta la API localmente. Describe cómo
preparar la colección HTTP, qué debe ocurrir en cada etapa y qué resultados se
observaron durante las pruebas de este proyecto.

La colección cubre autenticación, configuración de elección, centros y mesas,
partidos y candidaturas, empadronamiento, votación y publicación de resultados.
No reemplaza una prueba de aceptación contra RENAP: esa verificación depende de
credenciales autorizadas y de un CUI de prueba reconocido por el servicio.

## Requisitos

- Java 25, Docker Compose y un IDE con JetBrains HTTP Client.
- Un archivo `GT/.env` con las variables de configuración local. No compartas
  ese archivo ni agregues credenciales al repositorio.
- Para consultar RENAP, credenciales vigentes y un CUI de prueba autorizado.
- Para ejecutar la colección completa, una elección cuyas fechas permitan cada
  transición de estado.

## Preparar el entorno local

Desde la raíz del repositorio, copia el archivo de ejemplo y arranca los
servicios:

```bash
cp GT/.env.example GT/.env
cd GT
docker compose up --build
```

Completa `GT/.env` con la configuración del entorno local antes de probar
RENAP. Compose activa el perfil `demo`; crea una base local con datos ficticios.
La colección usa estas cuentas demo:

| Rol | Usuario | Contraseña |
|---|---|---|
| Administrador | `admin` | `Demo-Password-2026!` |
| Revisor | `reviewer` | `Demo-Password-2026!` |
| Ciudadano | CUI `2000000000001` | `Demo-Password-2026!` |

Las cuentas demo y los archivos precargados sirven para el flujo local. No
representan identidades ni documentos reales.

Copia el entorno de ejemplo de JetBrains HTTP Client si aún no tienes un
archivo privado:

```bash
cp GT/requests/http-client.env.json.example \
  GT/requests/http-client.private.env.json
```

Selecciona el entorno `private`. En este workspace, `GT/requests/http-client.private.env.json`
se preparó desde `GT/.env` y está ignorado por Git. En un checkout nuevo, copia
los valores `RENAP_BASE_URL`, `RENAP_TOKEN_URL`, `RENAP_CLIENT_ID` y
`RENAP_CLIENT_SECRET` de tu configuración local en las variables `renap...`
correspondientes del archivo privado. No incluyas esos valores en el archivo
de ejemplo.

Para consultar RENAP, abre el archivo del proyecto
`GT/requests/renap.http` (no el archivo temporal que IntelliJ genera desde
OpenAPI), selecciona `private` en **Run with** y ejecuta primero la solicitud
de token. La respuesta guarda
`access_token` en una variable global de la sesión HTTP Client. Después ejecuta
las solicitudes protegidas. Si la solicitud de token falla, las demás rutas
seguirán respondiendo `401`; confirma con el administrador de RENAP que las
credenciales tengan acceso a ese ambiente y scopes. El CUI incluido es solo el
ejemplo ficticio de la especificación; sustitúyelo únicamente por un CUI de
prueba autorizado confirmado por el administrador.

El archivo contiene comprobaciones automáticas para cada respuesta. IntelliJ
muestra el resultado en **Tests** dentro de **Services**. Ejecuta las solicitudes
en este orden:

1. Solicita el token OAuth.
2. Lista departamentos y consulta el departamento configurado.
3. Lista municipios del departamento y consulta el municipio configurado.
4. Consulta el CUI de prueba configurado en el entorno privado.

La colección no guarda respuestas JSON ni imprime nombres o fechas personales
en los tests. La interfaz HTTP Client puede guardar las respuestas localmente;
no compartas ni agregues esos archivos al repositorio.

Para registrar una cuenta nueva en la API electoral, usa un CUI de prueba
permitido por RENAP. Para partidos y candidaturas, los archivos de demostración
ya tienen UUID en el entorno. No guardes tokens ni datos personales en
capturas o archivos de evidencia.

## Ejecutar la colección

Abre `GT/requests/electoral-flow.http` y ejecuta las solicitudes en orden. La
colección asigna los tokens al iniciar sesión y captura los UUID de elección,
centro, partido y candidatura desde las respuestas.

`electoral-flow.http` está pensada para un despliegue con el perfil `prod` y la
base de datos **vacía** (sin migraciones demo). Cada solicitud tiene su prueba
(`client.test`) y la colección completa recorre el ciclo de la elección, desde
la configuración hasta la publicación de resultados definitivos. Necesita:

- Las variables `IDENTITY_ADMIN_LOGIN/PASSWORD/EMAIL` e
  `IDENTITY_REVIEWER_LOGIN/PASSWORD/EMAIL` en el entorno de la aplicación.
  Al arrancar se crean el administrador y el revisor si todavía no existen.
- Que el ciudadano (`citizenCui`) y los candidatos estén habilitados en RENAP.
  El ciudadano se registra solo en el paso 4 (si ya existe, responde 409 y el
  flujo continúa).
- `APP_TESTING_CLOCK_ENABLED=true` **solo en un entorno aislado de
  validación**: la colección mueve el reloj de prueba para pasar por todas las
  fases y al final restaura la hora. En producción real el reloj queda
  deshabilitado y cada transición se ejecuta cuando llega su fecha.
- Un `electionCode` distinto en cada corrida sobre la misma base.

```bash
cd GT/requests
docker run --rm --network host -v "$PWD":/workdir jetbrains/intellij-http-client \
  --no-progress -t 40000 -p http-client.private.env.json -e private \
  electoral-flow.http
```

Validación del 20/12/2026 con el perfil `prod`, base vacía y RENAP real:
83 solicitudes, 0 pruebas fallidas. Repetida el 22/12/2026 con los casos negativos
nuevos: 87 solicitudes, 0 pruebas fallidas.

`./scripts/entorno-prueba.sh iniciar` levanta ese entorno desde cero y
`./scripts/entorno-prueba.sh probar` ejecuta esta misma colección.

Para recorrer las secuencias junto con los estados, validaciones y ramas de
error documentados, usa también
`GT/requests/electoral-flow-integrated.http`. Esta colección separada incluye
el caso sin token, la revisión sin motivo, el intento de votar dos veces y la
secuencia de resultados. Ejecuta las solicitudes una por una y en orden; los
casos negativos están identificados en el nombre y en la respuesta esperada.
Usa una base local desechable, ya que el flujo crea una elección y registros
permanentes en esa base. El Compose local carga las cuentas demo (admin,
reviewer y ciudadanos) pero no precarga la elección, partidos, candidaturas,
empadronamientos ni archivos de ejemplo. La colección integrada sube sus cuatro
archivos propios al iniciar el flujo. Si ya existe una elección no publicada en
esa base, restablece el stack: la regla de negocio impide crear otra hasta
publicar la anterior.

También puedes ejecutar la colección integrada completa desde la terminal con el
cliente oficial de JetBrains en Docker (no requiere el IDE):

```bash
cd GT/requests
docker run --rm --network host -v "$PWD":/workdir jetbrains/intellij-http-client \
  --no-progress -t 40000 -p http-client.private.env.json -e private \
  electoral-flow-integrated.http
```

La colección registra la cuenta del ciudadano de prueba (`citizenCui`) validando
el CUI en RENAP, importa los catálogos territoriales y crea el centro y la
candidatura a alcaldía en el municipio de residencia que RENAP reporta para ese
ciudadano (`renapDepartmentCode` / `renapMunicipalityCode`), porque el
empadronamiento asigna la mesa según ese municipio. Validación del 20/12/2026
contra RENAP real en un stack limpio: 46 solicitudes, 0 pruebas fallidas.

Al terminar la validación, puedes devolver el stack Compose local al estado
inicial con las cuentas seed, quitando la elección y los datos generados
durante las pruebas:

```bash
cd GT
./scripts/reset-local-demo-data.sh
```

El script pide escribir `RESET LOCAL DEMO DATA` antes de continuar. Borra los
volúmenes Compose de PostgreSQL y MinIO de este proyecto, luego reconstruye e
inicia el stack; al iniciar, el perfil `demo` vuelve a cargar las cuentas seed,
dejando vacíos los datos electorales y el almacenamiento de archivos. También
se pierde cualquier otro dato local guardado en esos volúmenes. No lo ejecutes
si el Compose apunta a un entorno compartido o real.

La secuencia principal es:

1. Inicia sesión con las cuentas demo o registra un ciudadano autorizado.
   Los pasos 2a a 2c importan desde RENAP los catálogos de departamentos y
   municipios a las tablas `renap.department` y `renap.municipality`, prueban
   que solo el administrador puede hacerlo (403) y consultan la copia local.
   La importación también se ejecuta al arrancar la aplicación.
2. Crea la elección, el centro y la mesa. Los pasos 6a a 6i crean, modifican y
   eliminan una mesa extra, modifican el centro, prueban un municipio que no
   pertenece al departamento según RENAP (400) y consultan centros, mesas
   disponibles y ocupación.
3. Registra el partido. Los pasos 8a a 8e lo observan con motivo, lo consultan
   como representante (con historial), lo corrigen y reenvían
   (`OBSERVADO → PENDIENTE`), prueban un reenvío inválido (409) y listan los
   partidos pendientes. Después apruébalo con el usuario revisor.
4. Registra las candidaturas. Los pasos 11a a 11d observan, corrigen y reenvían
   la candidatura presidencial y la consultan como representante; luego se
   aprueban.
5. Programa la elección cuando venza el plazo de candidaturas.
6. Empadrona al ciudadano mientras la elección está programada. No se envía
   cuerpo: el municipio de residencia lo obtiene el backend de RENAP. Los pasos
   16a y 16b consultan el reporte de ocupación y prueban que solo el
   administrador puede verlo (403).
7. Abre la elección dentro de su horario de votación, consulta la papeleta y
   registra el voto.
8. Cierra la elección después del horario de votación y publica los resultados
   preliminares y definitivos, en ese orden.
9. Consulta los resultados como JSON y PDF, la participación y las
   notificaciones.

Para que la programación de la elección funcione, debe existir al menos una
candidatura presidencial aprobada y una candidatura a alcaldía aprobada para
cada municipio que tenga centro de votación. Cada candidatura requiere un CUI
distinto del representante del partido y aceptado por RENAP. Si el representante
usa una cuenta nueva, inicia sesión con esa cuenta antes de subir los archivos:
los archivos deben pertenecer al ciudadano que registra el partido.

La colección lee las fechas de `partyDeadline`, `candidacyDeadline`,
`registrationDeadline`, `votingStart` y `votingEnd` del entorno privado. Los
valores de ejemplo son futuros; ajústalos a un calendario que puedas ejecutar
en tu entorno. La programación requiere que venza el plazo de candidaturas,
el registro debe ocurrir antes del plazo de empadronamiento y la apertura/cierre
deben respetar el horario de votación. No adelantes fechas en una base compartida
o de producción. Para demostrar transiciones pasadas, utiliza una base aislada
de pruebas y documenta cualquier cambio manual del calendario.

En los perfiles locales `dev` y `demo`, el reloj de la API se puede consultar y
ajustar con `GET /test/clock` y `PUT /test/clock`. Ambos requieren un JWT de
administrador. En `prod`, la ruta está deshabilitada por defecto; solo se activa
al configurar explícitamente `APP_TESTING_CLOCK_ENABLED=true`.

**No habilites esa variable en el sistema electoral productivo real.** Cambia
el reloj compartido de la instancia y puede permitir transiciones antes o
después de sus fechas reales. Úsala solo en un despliegue aislado de pruebas.
Los cambios se registran en el log de la aplicación, viven en memoria y al
reiniciar el servicio el reloj vuelve a la hora real.

Si ejecutas la colección integrada con el perfil `prod` en tu máquina, activa
`APP_TESTING_CLOCK_ENABLED=true` únicamente en la configuración local de ese
proceso/Compose y reinícialo. No cambies el valor predeterminado de
`application-prod.properties`. La colección guarda la hora inicial del reloj,
avanza por las fechas del entorno HTTP y ofrece una última solicitud para
restaurarla; ejecuta esa solicitud al terminar. Asegúrate también de que las
variables locales de base de datos, correo, almacenamiento y RENAP no apunten a
servicios compartidos o reales antes de ejecutar el flujo.

Ten en cuenta que `application.properties` define `prod` como perfil
predeterminado, pero `GT/compose.yaml` establece explícitamente
`SPRING_PROFILES_ACTIVE=demo`; por eso Compose ejecuta la colección con `demo`.
Compose además define `APP_FLYWAY_DEMO_FIXTURES=false`, opción que mantiene los
seeds de identidad y omite las fixtures electorales de los módulos demo. En
ejecuciones directas con el perfil `demo`, las fixtures siguen activas por
defecto. El opt-in del reloj solo hace falta si arrancas la aplicación localmente
sin ese override y realmente queda activo el perfil `prod`.

```http
GET http://localhost:8080/api/v1/test/clock
Authorization: Bearer <adminToken>

PUT http://localhost:8080/api/v1/test/clock
Authorization: Bearer <adminToken>
Content-Type: application/json

{"instant":"2027-02-16T00:00:00Z"}
```

Ejecuta la colección hasta aprobar ambas candidaturas, adelanta el reloj a una
fecha posterior al plazo de candidaturas y programa la elección. Empadrona al
ciudadano antes del plazo de registro; luego adelanta el reloj al inicio de la
votación para abrir y emitir el voto, y finalmente a una hora posterior al
cierre para cerrar la elección y publicar resultados. Los timestamps deben
llevar zona horaria, por ejemplo `Z` para UTC.

## Respuestas esperadas

La tabla resume las respuestas HTTP esperadas. Las respuestas exitosas incluyen
recursos o resultados JSON; el login devuelve `accessToken` y `tokenType`. Las
solicitudes de descarga de PDF devuelven `application/pdf`.

| Etapa | Solicitud | Respuesta esperada |
|---|---|---|
| Login | `POST /auth/login` | `200`; respuesta con `accessToken` y `tokenType: "Bearer"` |
| Crear elección | `POST /elections` | `201`; elección con UUID |
| Crear centro y mesa | `POST /elections/{id}/centers`, `POST /centers/{id}/tables` | `201` |
| Registrar partido | `POST /elections/{id}/parties` | `201`; partido en estado pendiente |
| Revisar partido | `POST /parties/{id}/reviews` | `200`; estado aprobado |
| Registrar candidatura | `POST /elections/{id}/candidacies` | `201`; candidatura en estado pendiente |
| Revisar candidatura | `POST /candidacies/{id}/reviews` | `200`; estado aprobado |
| Consultar listas públicas | `GET /public/elections/{id}/parties` y `/candidacies` | `200`; recursos aprobados |
| Programar elección | `POST /elections/{id}/schedule` | `200`; estado programado |
| Empadronar | `POST /elections/{id}/registration` | `201`; asignación de centro y mesa |
| Abrir elección y consultar papeleta | `POST /elections/{id}/open`, `GET /elections/{id}/ballot` | `200` |
| Emitir voto | `POST /elections/{id}/vote` | `200`; participación aceptada una sola vez |
| Cerrar y publicar resultados | `POST /elections/{id}/close` y endpoints de publicación | `200`; primero preliminar, después definitivo |
| Consultar resultados | `GET /public/elections/{id}/results/final` | `200` JSON o `200` PDF según `Accept` |
| Consultar participación y notificaciones | endpoints de participación y notificaciones | `200` |
| Acceso privado sin permiso | `GET /files/{id}` | `401` o `403` |

Los errores de negocio se presentan como `application/problem+json`. Por
ejemplo, una transición fuera de calendario devuelve un conflicto; revisa
`detail`, `status` y `traceId` antes de continuar.

## Resultados observados

**Ejecución aislada del flujo local:** se completaron elección, centro/mesa,
partido/revisión, candidaturas/revisiones, programación, empadronamiento,
apertura, papeleta, voto, cierre, publicación preliminar/final y consultas.
Las operaciones principales respondieron `200` o `201`; los resultados
definitivos devolvieron ocho líneas JSON y un PDF válido. La participación fue
de un votante registrado, una papeleta aceptada y 100 %. Mailpit registró
cuatro mensajes.

Esa prueba usó cuentas y archivos demo, un stub local de RENAP y fechas
adelantadas únicamente en la base aislada. **No es una ejecución contra datos
reales de RENAP.**

**Prueba de RENAP desde IntelliJ:** la salida compartida muestra que el token
OAuth y `GET /departments` respondieron `200`. La colección ahora incluye tests
para los cinco endpoints de lectura y utiliza el CUI de prueba proporcionado
por el usuario. No se ha confirmado aquí el resultado de los otros cuatro
endpoints; ejecútalos desde `renap.http` y revisa **Tests** en IntelliJ.

Una verificación automatizada posterior, usando `GT/.env`, recibió `HTTP 403`
en OAuth. Si IntelliJ sí obtiene el token, compara las credenciales del entorno
privado seleccionado con la configuración autorizada. No imprimas el token ni
la respuesta del endpoint de ciudadanos.

## Solucionar errores de RENAP

La búsqueda de ciudadanos usa el método HTTP personalizado `QUERY`, porque
RENAP recibe los filtros en el cuerpo JSON. Si IntelliJ muestra
“Cannot execute request because no suitable runners were found”, registra el
método: coloca el cursor sobre `QUERY` en `renap.http`, presiona **Alt+Enter**
y selecciona **Add custom HTTP method**. También puedes agregar `QUERY` en
**Settings | Tools | HTTP Client | Custom HTTP methods** y volver a ejecutar la
solicitud. No lo cambies a `GET`: ese método no corresponde a la operación
documentada por RENAP.

Si la autenticación devuelve `403`, confirma con el administrador de la
integración que `RENAP_CLIENT_ID`, `RENAP_CLIENT_SECRET` y `RENAP_SCOPE`
correspondan al ambiente configurado. No pegues esos valores en tickets,
capturas ni el historial del shell.

Cuando OAuth responda correctamente, prueba primero el registro de un
ciudadano de prueba desde la colección. El sistema consulta
`GET {RENAP_BASE_URL}/citizens/{cui}`. Una respuesta `404` significa que el
servicio no encontró ese CUI; otros errores se reportan como fallos de
integración. No uses CUI de terceros sin autorización.

## Cerrar la prueba

Confirma que los resultados incluyan el voto emitido, que la descarga JSON y
PDF corresponda a la misma elección y que la participación coincida con el
registro aceptado. Revisa Mailpit en `http://localhost:8025` y detén los
servicios locales al terminar:

```bash
cd GT
docker compose down
```
