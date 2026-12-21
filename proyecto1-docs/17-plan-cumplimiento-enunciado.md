# Plan de cierre para cumplir el enunciado

**Fecha de revisión:** 19-dic-2026
**Fecha de entrega:** 21-dic-2026, 18:00
**Alcance:** cerrar brechas verificables del enunciado sin rehacer lo que ya está implementado.

## Situación de partida

El proyecto ya tiene los cuatro módulos de negocio, persistencia PostgreSQL con
Flyway, seguridad, integración con RENAP y correo, endpoints del flujo
electoral, documentación de arquitectura y ADR. El OpenAPI describe las rutas
revisadas del backend.

En la línea base previa a esta implementación se identificaron brechas que
impedían afirmar que se cumplía todo:

1. Los archivos se guardan en disco local; el adaptador de MinIO aún no está
   implementado.
2. Los resultados definitivos no ofrecen exportación PDF ni negociación
   `application/json` / `application/pdf` en el mismo endpoint.
3. No se encontraron las tres pruebas de integración exigidas: concurrencia de
   empadronamiento, voto único concurrente e integridad/unicidad de partido.
4. La cobertura mínima del 50 % no está demostrada. Hay que comprobar que
   JaCoCo mide los handlers que realmente existen y generar un reporte válido.
5. No se encontró una colección ejecutable de peticiones organizada por flujo.
6. La imagen de Docker Hub, la ejecución desde esa imagen, la evidencia y las
   cantidades mínimas de datos demo aún deben demostrarse.

Los documentos de arquitectura, C4 y ADR ya existían, pero se deben contrastar
con las implementaciones reales antes de entregarlos. La existencia de Compose
no prueba por sí sola el uso de MinIO.

## Orden de trabajo y criterios de salida

### Fase 1 — Establecer una línea base reproducible

- Revisar `git status` y separar cambios previos de los que se incluirán en la
  entrega.
- Ejecutar pruebas y build con la versión de Java acordada para el proyecto.
- Ejecutar la aplicación con PostgreSQL, Mailpit y MinIO desde Compose; anotar
   fallos ambientales por separado de fallos del proyecto.
- Confirmar qué perfiles activan los datos demo y verificar las migraciones.

**Criterio de salida:** existe un resultado de build/pruebas reproducible y se
sabe qué servicios arrancan y qué limitaciones son ambientales.

### Fase 2 — Completar almacenamiento externo de archivos

- Implementar el adaptador S3 compatible con MinIO detrás de `FileStoragePort`;
  configurar endpoint, bucket y credenciales por ambiente.
- Asegurar la inicialización del bucket en Compose y que la aplicación espere
  a que el servicio esté listo.
- Mantener en PostgreSQL solo referencias y metadatos; no guardar el contenido
  en el disco del backend.
- Verificar validación de tamaño/tipo, acceso público solo para logos y fotos
  aprobados, y autorización para documentos privados.
- Probar carga, consulta y descarga autorizada, además del rechazo de acceso
  no autorizado. Corregir el ADR y C4 si describen algo distinto del sistema.

**Criterio de salida:** un archivo cargado desde la API aparece en MinIO, puede
descargarse según su autorización y no depende del sistema de archivos local.

### Fase 3 — Entregar resultados definitivos en JSON y PDF

- Modificar el endpoint de resultados definitivos para responder en JSON o
  PDF según `Accept`, sin cambiar los datos del conteo.
- Generar el PDF con los resultados definitivos por cargo y ámbito, incluyendo
  votos en blanco, totales y porcentajes.
- Verificar que la elección solo llegue a `PUBLICADA` después de la publicación
  definitiva y de la publicación preliminar requerida.
- Actualizar `docs/openapi.yaml` y la colección de peticiones para ambos tipos
  de respuesta.

**Criterio de salida:** el mismo endpoint devuelve JSON con
`Accept: application/json` y un PDF válido con `Accept: application/pdf`; ambos
representan el mismo resultado definitivo.

### Fase 4 — Añadir las pruebas de integración obligatorias

Usar PostgreSQL real mediante Testcontainers y Flyway, no mocks de repositorio:

1. Enviar empadronamientos concurrentes a una mesa con capacidad limitada y
   comprobar que la ocupación nunca supera la capacidad y que cada padrón se
   registra junto con su asignación.
2. Enviar votos simultáneos para el mismo ciudadano y elección y comprobar
   que solo se acepta una papeleta y una participación.
3. Intentar persistir partidos que violen la restricción de unicidad requerida
   y comprobar que la base de datos rechaza el duplicado.

- Asegurar que las pruebas no se omitan silenciosamente cuando Docker falta en
  la verificación final de entrega.
- Ejecutar varias veces las pruebas concurrentes para detectar resultados
  intermitentes.

**Criterio de salida:** las tres pruebas pasan contra PostgreSQL y verifican
los resultados persistidos, no solo el código HTTP.

### Fase 5 — Demostrar cobertura y completar datos de demostración

- Revisar los patrones de inclusión de JaCoCo: los casos de uso están bajo
  `usecases`, por lo que la configuración debe medir sus handlers reales y las
  reglas de dominio, excluyendo endpoints, configuración y DTO.
- Ejecutar `verify` en el JDK usado para la entrega; confirmar el porcentaje en
  el reporte HTML/XML y que la regla de 50 % falla si no se alcanza.
- Auditar las semillas `demo` con consultas de conteo: 3 partidos aprobados,
  2 departamentos, 3 municipios, 6 centros, 12 mesas, 50 cuentas, 50
  empadronados, 30 papeletas y al menos una solicitud pendiente, observada y
  rechazada de cada tipo.
- Comprobar que los datos sean coherentes con capacidades, municipios,
  candidaturas y privacidad del voto.

**Criterio de salida:** `./mvnw verify` genera un reporte válido y alcanza al
menos 50 % de cobertura de líneas de lógica de negocio; las consultas de
verificación confirman cada cantidad de demo.

### Fase 6 — Preparar evidencia y entrega

- Crear una colección `.http`, Postman o Yaak ordenada por flujo: autenticación,
  elección, centros/mesas, partidos/revisión, candidaturas/revisión,
  empadronamiento, voto, cierre, publicación, consultas y archivos.
- Incluir variables de entorno sin credenciales reales y casos negativos:
  fechas/estados inválidos, 401, 403, duplicados, falta de capacidad, fallo
  controlado de RENAP y descarga privada sin autorización.
- Capturar evidencia verificable de correo en Mailpit, archivo en MinIO,
  registro de notificaciones, error Problem Details de RENAP y resultados
  definitivos en JSON/PDF.
- Revisar el diagrama físico de tablas, C4, ADR, estrategia RENAP y modelo de
  privacidad contra el código final.
- Construir y etiquetar una imagen versionada, publicarla en Docker Hub y
  probar Compose usando la imagen publicada, no `build`.
- Revisar configuración de ejemplo y secretos del repositorio/historial.
- Actualizar el README con perfiles, herramienta de colección, orden de
  ejecución y comandos de arranque/verificación.

**Criterio de salida:** otra persona puede clonar el repositorio, arrancar el
stack con la imagen publicada, ejecutar el flujo documentado y reproducir la
evidencia sin secretos.

## Priorización si el tiempo no alcanza

La prioridad es cerrar primero requisitos funcionales y pruebas que actualmente
faltan:

1. MinIO real y control de acceso a archivos.
2. Resultados definitivos JSON/PDF.
3. Tres pruebas de integración con PostgreSQL.
4. JaCoCo ≥ 50 % medido correctamente.
5. Datos demo mínimos y coherentes.
6. Colección ejecutable y evidencias.
7. Imagen publicada, smoke test y consistencia final de documentos.

No se debe afirmar cumplimiento total si alguna salida de estas fases no se
puede demostrar. Si una limitación del entorno impide una verificación, dejarla
identificada explícitamente y no marcar el requisito como cumplido.

## Smoke test de aceptación

Desde un clon limpio y con Docker disponible:

1. Arrancar Compose con la imagen etiquetada y comprobar API, PostgreSQL,
   Mailpit y MinIO.
2. Abrir Swagger UI y ejecutar el flujo electoral de la colección.
3. Verificar 401 sin token, 403 con rol incorrecto y Problem Details ante el
   fallo controlado de RENAP.
4. Verificar correos, carga y autorización de archivos.
5. Confirmar voto único, cierre y publicación, y descargar resultados
   definitivos como JSON y PDF.
6. Ejecutar `./mvnw verify`, confirmar las tres pruebas de integración y
   revisar JaCoCo ≥ 50 %.

## Avance de implementación y verificación

**Verificado el 19-dic-2026.** La línea base anterior se conserva para explicar
el alcance del plan; el estado que sigue refleja la implementación realizada.

| Requisito | Estado verificado |
|---|---|
| Almacenamiento MinIO/S3 | Adaptador, configuración por ambiente, bucket privado, Compose con volumen y health check. En el stack de Compose se verificó la descarga pública de un logo aprobado (HTTP 200), la descarga de un documento privado por su propietario (HTTP 200) y el rechazo al acceso anónimo y de otro ciudadano (HTTP 403). El stack usó la imagen `minio/minio:latest` disponible localmente; el tag fijado de Quay no pudo descargarse en este entorno. |
| Resultados JSON/PDF | El endpoint negocia `application/json` y `application/pdf`; renderer y pruebas automatizadas agregados. |
| Integración PostgreSQL | Las pruebas de capacidad concurrente, voto único y unicidad de partido pasan con PostgreSQL Testcontainers. |
| Cobertura | `./mvnw verify` pasa y JaCoCo reporta 75,2 % de líneas para las clases Handler de casos de uso y clases de dominio incluidas por la regla, sobre el umbral de 50 %. |
| Datos demo | Se añadieron pruebas de cantidades mínimas y materialización de objetos demo en MinIO. |
| Colección de flujo | Se agregó `GT/requests/electoral-flow.http` y un entorno de ejemplo sin credenciales reales. Se vincularon los UUID de candidaturas y archivos y los tokens por rol. El registro con CUI nuevo depende de RENAP; las transiciones electorales dependen de las fechas configuradas. |
| Stack Compose | Compose arrancó con PostgreSQL, Mailpit, MinIO y API; Swagger respondió 200 y el inicio de sesión demo respondió 200. |
| Imagen del backend | Se construyó y probó localmente como `tse-backend:local`; Compose arrancó con `--no-build`, y Swagger e inicio de sesión demo respondieron 200. El repositorio elegido es `tse/tse-backend`, pero no se publicó porque Docker Hub no tiene una sesión iniciada en este entorno. |
| Contexto de Docker | Se agregó `GT/.dockerignore`; el contexto de build bajó de aproximadamente 88 MB a 105 KB. |
| Flujo electoral | Se ejecutó por la API en un stack aislado: elección, centro/mesa, partido y revisión, candidaturas y revisiones, consulta pública, programación, empadronamiento, apertura, papeleta, voto, cierre, publicación preliminar/definitiva y resultados JSON/PDF. Se confirmó un empadronamiento, una papeleta aceptada, 8 líneas de resultados, participación de 100 % y 4 correos en Mailpit. Para cubrir fechas pasadas, se avanzó el calendario únicamente en la base aislada de prueba; las consultas de candidatos usaron un stub local de RENAP, no el servicio real. |

La verificación no equivale todavía a cumplimiento total de la entrega. Faltan
iniciar sesión en Docker Hub, publicar una imagen versionada en `tse/tse-backend`
y probarla desde ese registro, adjuntar capturas o logs formales para la entrega
y completar la validación con RENAP real. El intento OAuth real, repetido con
las credenciales indicadas en `GT/.env`, respondió HTTP 403; no se recibió
token ni se consultó un ciudadano. La configuración no incluye un CUI de
prueba. La ejecución local del flujo usó un stub de RENAP y avanzó las fechas
solo en la base aislada. Para reproducir el arranque en este entorno se
sobrescribió `MINIO_IMAGE` con la imagen MinIO ya presente localmente; el tag
predeterminado de Quay requiere verificación en un entorno con acceso al
registro. Compose permite configurar el nombre de la imagen del backend
mediante `APP_IMAGE`.
