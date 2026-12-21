# Universidad de San Carlos de Guatemala
**Centro Universitario de Occidente (CUNOC)**  
**División de Ciencias de la Ingeniería**  
**Curso:** Software Avanzado  
**Proyecto 1 — Escuela de Vacaciones Diciembre 2026**

---

## Objetivos generales
* Diseñar e implementar una solución de software que responda a las necesidades de un proceso electoral simulado, aplicando los conceptos vistos en clase magistral y laboratorio.
* Diseñar e implementar una aplicación con arquitectura de monolito modular, con límites de dominio claros y adecuada separación de responsabilidades.

## Objetivos específicos
* Identificar límites de dominio y documentar decisiones mediante modelos de arquitectura y ADR.
* Aplicar buenas prácticas de diseño, separación de responsabilidades, pruebas automatizadas y persistencia de información.
* Integrar servicios externos para la consulta de ciudadanos, la notificación a usuarios y la gestión de archivos, justificando la selección de cada solución.
* Implementar comunicación entre módulos y preservar la consistencia de las operaciones de negocio.
* Construir, probar, publicar y ejecutar aplicaciones mediante contenedores.

---

## Descripción
El Tribunal Supremo Electoral (TSE), representado por una institución ficticia para este proyecto, requiere desarrollar un sistema que centralice los procesos de inscripción de organizaciones políticas, registro y aprobación de candidaturas, empadronamiento de ciudadanos, preparación de centros y mesas electorales, emisión de votos y publicación de resultados. El sistema debe permitir a los ciudadanos consultar la información del proceso y conocer el avance de la jornada electoral.

La institución dispone de un servicio independiente que proporciona información de ciudadanos. La solución deberá consumirlo e integrar servicios externos para notificar a los usuarios y gestionar archivos. Se requiere una aplicación con arquitectura de monolito modular.

### Alcance del proyecto
Se trabajará **exclusivamente el backend**. El sistema es una simulación académica inspirada en las elecciones de 2027; las reglas de este enunciado prevalecen para efectos de calificación y no pretenden reproducir la normativa electoral vigente.

---

## Flujo general del proceso electoral
Cada elección avanza por fases secuenciales. El estado de la elección determina qué operaciones están permitidas y las fechas límite las restringen dentro de cada fase. Las transiciones de estado las ejecuta el administrador (sección 2).

```mermaid
flowchart TD
    subgraph CONFIG [CONFIGURACIÓN - Estado inicial de la elección]
        direction LR
        P1["<b>1. Administrador</b><br/>Crear la elección<br/>con sus fechas límite"]
        P2["<b>2. Representante</b><br/>Inscribir partidos<br/>hasta el límite de partidos"]
        P3["<b>3. Revisor</b><br/>Revisar partidos<br/>aprueba, observa o rechaza"]
        P4["<b>4. Partido aprobado</b><br/>Inscribir candidaturas<br/>hasta el límite de candidaturas"]
        P5["<b>5. Revisor</b><br/>Revisar candidaturas<br/>aprueba, observa o rechaza"]

        P1 --> P2 --> P3 --> P4 --> P5
        P3 -.->|"observado: el representante corrige"| P2
        P5 -.->|"observada: el representante corrige"| P4

        PARALELO["<b>En paralelo, desde el paso 1:</b> el administrador crea, modifica o elimina centros y mesas."]
        P1 -.-> PARALELO
    end

    PROG["<b>PROGRAMADA</b><br/><b>Empadronamiento</b><br/>Los ciudadanos se empadronan hasta el límite de empadronamiento"]
    ABI["<b>ABIERTA</b><br/><b>Votación</b><br/>Los ciudadanos emiten su papeleta hasta el cierre de la jornada"]
    CER["<b>CERRADA</b><br/><b>Escrutinio</b><br/>Automático al cerrar. El administrador publica resultados preliminares"]
    PUB["<b>PUBLICADA</b><br/><b>Resultados definitivos</b><br/>Consulta en JSON o exportación a PDF"]

    CONFIG -->|"<b>programar</b><br/>vencido el límite de candidaturas y cumplidas las condiciones de la sección 2"| PROG
    PROG -->|"<b>abrir</b><br/>desde el inicio de la jornada"| ABI
    ABI -->|"<b>cerrar</b><br/>desde el cierre de la jornada"| CER
    CER -->|"<b>publicar</b><br/>resultados definitivos"| PUB

    CONSULTA["<b>Consulta pública de participación:</b> desde la apertura, sin autenticación"]
    ABI ~~~ CONSULTA
    CER ~~~ CONSULTA
    PUB ~~~ CONSULTA
```
*Figura 1. Flujo general del proceso electoral.*

### Matriz de operaciones por estado

| Operación | CONFIGURACIÓN | PROGRAMADA | ABIERTA | CERRADA | PUBLICADA |
| :--- | :---: | :---: | :---: | :---: | :---: |
| Inscribir y corregir partidos | Hasta el límite | No | No | No | No |
| Inscribir y corregir candidaturas | Hasta el límite | No | No | No | No |
| Revisar solicitudes | Sí | No | No | No | No |
| Crear, modificar o eliminar centros y mesas | Sí | No | No | No | No |
| Empadronarse | No | Hasta el límite | No | No | No |
| Emitir voto | No | No | Hasta el cierre de la jornada | No | No |
| Consultar participación | No | No | Sí | Sí | Sí |
| Publicar resultados preliminares | No | No | No | Sí | No |
| Consultar resultados preliminares | No | No | No | Tras su publicación | No |
| Consultar resultados definitivos y exportar a PDF | No | No | No | No | Sí |

---

## Preparación electoral

### 1. Usuarios y permisos
El sistema debe permitir el inicio de sesión y el autorregistro de ciudadanos. Se requieren como mínimo los siguientes perfiles:

| Perfil | Origen de la cuenta | Responsabilidades |
| :--- | :--- | :--- |
| **Administrador electoral** | Precargado | Gestionar elecciones y su calendario, centros, mesas, transiciones de estado, publicación de resultados y reportes. |
| **Revisor electoral** | Precargado | Revisar solicitudes de partidos y candidaturas; aprobar, rechazar u observar. |
| **Ciudadano** | Autorregistro | Solicitar empadronamiento, consultar su asignación y emitir su voto simulado. |
| **Representante de partido** | Ciudadano que registra un partido | Registrar y dar seguimiento a su partido y a sus candidaturas. |

No se requiere un módulo de gestión de usuarios. El administrador inicial y los revisores se crean al arrancar la aplicación a partir de configuración externa, como variables de entorno o directamente desde base de datos. Los datos de demostración se cargan mediante migraciones de Flyway exclusivas del perfil de demostración. Las contraseñas ficticias de demostración pueden versionarse; las credenciales de servicios externos, no.

El ciudadano se registra con su CUI, un correo electrónico de prueba y una contraseña, e inicia sesión con su CUI y contraseña. El registro solo procede si el CUI existe en el servicio de ciudadanos y se encuentra habilitado; cada CUI puede tener una sola cuenta. La verificación de identidad se limita a comprobar el CUI en el servicio de ciudadanos; no se verifica que el correo pertenezca a su titular. El permiso de representante no se asigna manualmente: corresponde al ciudadano que registró el partido.

La consulta pública es anónima: no requiere cuenta ni autenticación y permite consultar partidos y candidaturas aprobados, participación y resultados publicados.

La visibilidad de la información se rige por las siguientes reglas:

| Información | Puede consultarla |
| :--- | :--- |
| Partidos y candidaturas aprobados, participación y resultados publicados | Cualquier persona, sin autenticarse. |
| Partidos y candidaturas en cualquier estado, con sus documentos e historial de revisiones | El representante (solo los propios), los revisores y el administrador. |
| Empadronamiento y papeleta de un ciudadano | El propio ciudadano. |
| Datos individuales del padrón y reportes de ocupación | El administrador. |

---

### 2. Calendario y gestión de elecciones
Toda elección incluye siempre ambos cargos: **presidencia** y **alcaldía**. Solo puede existir una elección que no se encuentre en estado `PUBLICADA` a la vez. Las fechas de la elección pueden modificarse mientras se encuentre en estado `CONFIGURACION`, respetando el orden de los plazos. No se contempla cancelar elecciones, partidos ni candidaturas. Las fechas y horas de la elección y de las operaciones del sistema se interpretan en hora de Guatemala (`UTC-6`); las fechas que entrega RENAP siguen lo indicado en su contrato.

| Campo | Tipo | Obligatorio | Reglas |
| :--- | :--- | :---: | :--- |
| **Código** | Texto | Sí | Único. |
| **Nombre** | Texto | Sí | |
| **Límite de inscripción de partidos** | Fecha y hora | Sí | Anterior al límite de inscripción de candidaturas. |
| **Límite de inscripción de candidaturas** | Fecha y hora | Sí | Anterior al límite de empadronamiento. |
| **Límite de empadronamiento** | Fecha y hora | Sí | No posterior al inicio de la jornada. |
| **Inicio de la jornada** | Fecha y hora | Sí | Anterior al cierre. Es la fecha de referencia para verificar la mayoría de edad. |
| **Cierre de la jornada** | Fecha y hora | Sí | |
| **Estado** | `CONFIGURACION`, `PROGRAMADA`, `ABIERTA`, `CERRADA`, `PUBLICADA` | Automático | Inicia en `CONFIGURACION`. |

Las transiciones las ejecuta el administrador de forma manual; el sistema debe rechazar las que no cumplan su condición o no respeten el calendario.

| Estado origen | Estado destino | Condición |
| :--- | :--- | :--- |
| `CONFIGURACION` | `PROGRAMADA` | Venció el límite de inscripción de candidaturas; existe al menos una candidatura presidencial aprobada; cada municipio con centros tiene al menos una candidatura a alcaldía aprobada; existe al menos un centro y cada centro tiene al menos una mesa. |
| `PROGRAMADA` | `ABIERTA` | La hora actual es igual o posterior al inicio de la jornada. |
| `ABIERTA` | `CERRADA` | La hora actual es igual o posterior al cierre de la jornada. Se ejecuta el escrutinio. |
| `CERRADA` | `PUBLICADA` | Los resultados preliminares fueron publicados; se publican los resultados definitivos. |

```mermaid
stateDiagram-v2
    [*] --> CONFIGURACION
    CONFIGURACION: <b>CONFIGURACION</b><br/>Inscripción y revisión de partidos y candidaturas; centros y mesas.
    PROGRAMADA: <b>PROGRAMADA</b><br/>Empadronamiento; la papeleta, los centros y las mesas quedan congelados.
    ABIERTA: <b>ABIERTA</b><br/>Votación y consulta pública de participación.
    CERRADA: <b>CERRADA</b><br/>Sin nuevas papeletas; publicación de resultados preliminares.
    PUBLICADA: <b>PUBLICADA</b><br/>Resultados definitivos en JSON o PDF.

    CONFIGURACION --> PROGRAMADA : <b>programar</b><br/>vencido el límite de candidaturas y cumplidas las condiciones
    PROGRAMADA --> ABIERTA : <b>abrir</b><br/>desde el inicio de la jornada
    ABIERTA --> CERRADA : <b>cerrar y escrutar</b><br/>desde el cierre de la jornada; escrutinio automático
    CERRADA --> PUBLICADA : <b>publicar</b><br/>resultados definitivos, después de publicar los preliminares
    PUBLICADA --> [*]
```
*Figura 2. Estados de la elección.*

Las solicitudes que se encuentren en `PENDIENTE` u `OBSERVADO` al programar la elección quedan fuera de ella. Al programarla se congelan la papeleta y la estructura de centros y mesas.

---

### 3. Centros y mesas electorales
Los centros y las mesas pertenecen a una elección y solo pueden crearse, modificarse o eliminarse mientras esta se encuentre en estado `CONFIGURACION`. No se puede eliminar un centro ni cambiar su municipio si deja sin centros a un municipio con candidaturas a alcaldía activas.

| Entidad | Campo | Reglas |
| :--- | :--- | :--- |
| **Centro** | Código | Único dentro de la elección. |
| **Centro** | Nombre | Obligatorio. |
| **Centro** | Dirección | Obligatoria. |
| **Centro** | Departamento | Código de departamento de RENAP. |
| **Centro** | Municipio | Código de municipio de RENAP, perteneciente al departamento. |
| **Mesa** | Código | Único dentro del centro. |
| **Mesa** | Capacidad | Entero mayor que cero. |

La capacidad del centro será la suma de sus mesas. El sistema debe permitir consultar las mesas disponibles y su ocupación.

Las mesas solo pueden recibir a ciudadanos asignados en el padrón. La asignación se realizará a una mesa disponible del municipio de residencia del ciudadano, aplicando un criterio definido por el estudiante. **No debe excederse la capacidad de una mesa, incluso ante solicitudes concurrentes.**

---

### 4. Registro de partidos políticos
Cada partido se inscribe para una elección, mientras esta se encuentre en estado `CONFIGURACION` y antes de su límite de inscripción de partidos. El representante es el ciudadano autenticado que registra la solicitud.

| Campo | Tipo | Obligatorio | Reglas |
| :--- | :--- | :---: | :--- |
| **Elección** | Código de elección | Sí | La elección debe estar en `CONFIGURACION` y dentro del plazo de inscripción de partidos. |
| **Nombre** | Texto (máximo 100 caracteres) | Sí | Único entre los partidos activos de la misma elección. |
| **Siglas** | Texto (máximo 10 caracteres) | Sí | Únicas entre los partidos activos de la misma elección. |
| **Logotipo** | Imagen PNG o JPEG (máx. 2 MB) | Sí | Acceso público una vez aprobado el partido. |
| **Teléfono** | Texto (8 dígitos) | Sí | |
| **Documentación** | Archivo PDF (máx. 5 MB) | Sí | Privado: solo accesible para el representante, los revisores y el administrador. |
| **Representante** | CUI | Automático | Ciudadano autenticado. No puede representar más de un partido activo en la misma elección. |
| **Estado** | `PENDIENTE`, `OBSERVADO`, `RECHAZADO`, `APROBADO` | Automático | Inicia en `PENDIENTE`. |

Un partido se considera **activo** mientras no se encuentre en estado `RECHAZADO`. Esta definición aplica a la unicidad de nombre y siglas y a la restricción de representación. Para la unicidad, la comparación no distingue mayúsculas de minúsculas ni considera los espacios al inicio o al final.

#### Flujo de revisión
Los partidos y las candidaturas comparten el mismo flujo de revisión y pueden implementarlo con un mismo mecanismo.

| Estado origen | Estado destino | Actor | Condición |
| :--- | :--- | :--- | :--- |
| `(nueva solicitud)` | `PENDIENTE` | Representante | Registro dentro del plazo correspondiente. |
| `PENDIENTE` | `APROBADO` | Revisor | Elección en `CONFIGURACION`. |
| `PENDIENTE` | `OBSERVADO` | Revisor | Elección en `CONFIGURACION`; motivo obligatorio. |
| `PENDIENTE` | `RECHAZADO` | Revisor | Elección en `CONFIGURACION`; motivo obligatorio. |
| `OBSERVADO` | `PENDIENTE` | Representante | Corrección y reenvío dentro del plazo correspondiente. |

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDIENTE : registrar (representante, dentro del plazo)
    PENDIENTE --> APROBADO : aprobar (revisor)
    PENDIENTE --> OBSERVADO : observar con motivo (revisor)
    PENDIENTE --> RECHAZADO : rechazar con motivo (revisor)
    OBSERVADO --> PENDIENTE : corregir y reenviar (representante, dentro del plazo)
    APROBADO --> [*]
    RECHAZADO --> [*]
```
*Nota: Una solicitud observada cuyo plazo vence permanece en `OBSERVADO` y no participa en la elección. `APROBADO` y `RECHAZADO` son estados finales.*  
*Figura 3. Flujo de revisión de partidos y candidaturas.*

* `APROBADO` y `RECHAZADO` son estados finales.
* Una solicitud solo puede editarse en estado `OBSERVADO`. Pueden modificarse todos sus campos no automáticos, excepto la elección; al reenviarla se vuelven a validar todas sus reglas.
* No existen transiciones automáticas: una solicitud observada cuyo plazo vence permanece en `OBSERVADO` y no participa en la elección.
* Se debe conservar el historial de revisiones de cada solicitud: estado anterior y nuevo, motivo cuando corresponda, fecha y usuario que realizó la acción. El historial debe poder consultarse junto con el estado actual de la solicitud; no se exige versionar los datos de la solicitud.
* Se debe notificar el resultado de cada revisión al correo de la cuenta del representante.

---

### 5. Registro de candidaturas
Únicamente los partidos aprobados pueden registrar candidaturas, mientras la elección se encuentre en estado `CONFIGURACION` y antes de su límite de inscripción de candidaturas. Se manejarán dos cargos simplificados: **presidencia** (ámbito nacional) y **alcaldía** (ámbito municipal).

| Campo | Tipo | Obligatorio | Reglas |
| :--- | :--- | :---: | :--- |
| **Elección** | Código de elección | Sí | La elección debe estar en `CONFIGURACION` y dentro del plazo de inscripción de candidaturas. |
| **Partido** | Referencia | Automático | Partido del representante autenticado en esa elección; debe estar `APROBADO`. |
| **Ciudadano** | CUI | Sí | Debe existir y estar habilitado en RENAP, tener al menos 18 años en la fecha de inicio de la jornada y no ser el representante del partido que lo postula. No puede tener otra candidatura activa en la misma elección. Puede residir en cualquier municipio. |
| **Cargo** | `PRESIDENCIA` \| `ALCALDIA` | Sí | |
| **Municipio** | Código de municipio de RENAP | Solo para `ALCALDIA` | El municipio debe tener al menos un centro registrado en la elección. Debe omitirse cuando el cargo es `PRESIDENCIA`. |
| **Fotografía** | Imagen PNG o JPEG (máx. 2 MB) | Sí | Acceso público una vez aprobada la candidatura. |
| **Documento legal** | Archivo PDF (máx. 5 MB) | Sí | Privado. |
| **Estado** | `PENDIENTE`, `OBSERVADO`, `RECHAZADO`, `APROBADO` | Automático | Inicia en `PENDIENTE`. |

Cada partido puede tener como máximo una candidatura activa a `PRESIDENCIA` por elección y una candidatura activa a `ALCALDIA` por municipio y elección. Una candidatura se considera **activa** mientras no se encuentre en estado `RECHAZADO`. No se validan otros requisitos de elegibilidad del candidato. Las candidaturas siguen el flujo de revisión de la sección 4. Solo las candidaturas aprobadas se incorporan a la papeleta.

---

## Empadronamiento

### 6. Empadronamiento de ciudadanos
El ciudadano autenticado solicita su empadronamiento mientras la elección se encuentre en estado `PROGRAMADA` y antes de su límite de empadronamiento. Se debe verificar que exista en el servicio de ciudadanos, se encuentre habilitado según el dato provisto por dicho servicio y tenga al menos 18 años en la fecha de inicio de la jornada. Se utilizará el municipio de residencia validado para la asignación electoral.

| Campo | Reglas |
| :--- | :--- |
| **Elección** | Elección en `PROGRAMADA` y dentro del plazo de empadronamiento. |
| **Ciudadano** | Ciudadano autenticado. Un solo empadronamiento por elección. |
| **Mesa asignada** | Mesa con capacidad disponible del municipio de residencia del ciudadano. |
| **Fecha** | Automática. |

El empadronamiento no tiene estados: si se cumplen la elegibilidad y la capacidad, se registra junto con la mesa asignada; si no, el sistema debe responder con el motivo y no registrar nada. La ocupación del lugar en la mesa y el registro en el padrón deben confirmarse juntos: si uno falla, ninguno se conserva.

El municipio y la habilitación verificados al empadronarse se conservan para toda la elección. Tras completarse el proceso se enviará un correo con el centro y la mesa asignados, sin información sobre preferencias de voto.

---

### 7. Integración con el registro de ciudadanos
El docente proporcionará una API REST ficticia que representa al Registro Nacional de las Personas (RENAP simulado). La API ofrecerá:
* **Ciudadanos:** CUI, nombres, apellidos, fecha de nacimiento, códigos de departamento y municipio de residencia, indicador de habilitación y fecha de última actualización. Se contemplará la consulta individual por CUI y un listado paginado con filtros por CUI, departamento, municipio y fecha de actualización.
* **Catálogos territoriales:** listado y consulta individual de departamentos y municipios. Los departamentos y municipios del sistema electoral deben corresponder a los códigos de estos catálogos.

La API requiere autenticación y reporta errores en formato **Problem Details**. Para reflejar condiciones reales de integración, podrá presentar fallos y demoras aleatorias; además, CUI reservados producirán fallos deterministas que permitirán demostrar el manejo de errores. El servicio estará disponible en internet. El contrato, en formato OpenAPI, la URL del servicio y las credenciales se entregarán por separado.

El estudiante decidirá entre consulta bajo demanda, migración, sincronización o una estrategia híbrida, tanto para ciudadanos como para catálogos. Debe documentar cómo evita duplicados, verifica vigencia de datos, maneja errores de conexión y protege la información personal. La importación masiva no es obligatoria; la integración sí lo es.

---

## Jornada y resultados

### 8. Emisión del voto simulado
El ciudadano empadronado puede consultar su papeleta, con las candidaturas presidenciales y las de alcaldía de su municipio asignado. Al votar debe elegir exactamente una opción por cargo: una candidatura de su papeleta o el voto en blanco. Se rechaza la papeleta que omita un cargo; no existe el voto nulo. Solo se aceptan votos con la elección en estado `ABIERTA` y antes del cierre de la jornada.

Cada ciudadano emite una sola papeleta por elección. El registro de participación y la aceptación de la papeleta emitida deben confirmarse juntos, aun ante solicitudes simultáneas. Todo envío posterior a una papeleta aceptada, incluidos los reintentos, se rechaza con el código `409` indicando que el ciudadano ya votó; no se exige idempotencia. Una papeleta aceptada no puede editarse ni eliminarse.

La participación (quién votó) se registra por separado de la papeleta emitida (qué votó). **Ninguna tabla, evento, log, reporte ni correo puede relacionar a un ciudadano con sus selecciones.**

| Registro | Contenido | Restricciones |
| :--- | :--- | :--- |
| **Participación** | Elección, ciudadano y mesa. | Única por elección y ciudadano. |
| **Papeleta emitida** | Identificador aleatorio, elección, municipio y selecciones. | No debe contener referencias al ciudadano ni a la mesa. |
| **Selección** | Cargo y candidatura, o voto en blanco. | Una por cargo. |

---

### 9. Consulta de participación
Desde la apertura de la elección, también en los estados `CERRADA` y `PUBLICADA`, cualquier persona, sin necesidad de autenticarse, podrá consultar el total de ciudadanos empadronados, número de papeletas aceptadas, porcentaje de participación y abstención, a nivel nacional, departamental y municipal. No se publicarán preferencias de voto ni resultados por candidato antes de la publicación de los resultados preliminares.

---

### 10. Escrutinio y publicación
Al cerrar la elección, el sistema debe impedir nuevas papeletas y consolidar los votos aceptados por cargo, candidatura y ámbito. El escrutinio será automático. El administrador podrá publicar los resultados preliminares y, tras verificar los totales, los definitivos; ambas publicaciones corresponden al mismo conteo y solo cambia su estado de publicación.

Los porcentajes se calculan sobre el total de papeletas aceptadas del ámbito, incluidos los votos en blanco, con dos decimales. Los resultados presidenciales se presentan a nivel nacional, departamental y municipal; los de alcaldía, a nivel municipal. Los resultados tendrán un estado de publicación explícito:
* `SIN_PUBLICAR` al cerrar la elección.
* `PRELIMINAR` tras la primera publicación.
* `DEFINITIVO` tras la publicación definitiva, que lleva la elección al estado `PUBLICADA`.

Cada resultado publicado incluye, por cargo y ámbito, los votos por candidatura, los votos en blanco, los totales y los porcentajes. Los resultados definitivos se consultan en un mismo endpoint que responde en JSON o en PDF según el tipo solicitado por el cliente: `application/json` o `application/pdf`.

---

### 11. Consultas especiales
* Partidos y candidaturas, filtrados por estado, cargo y municipio cuando aplique.
* Empadronados y ocupación por departamento, municipio, centro y mesa, con capacidad disponible (solo el administrador).

Las consultas se entregarán en JSON, con filtros y paginación cuando corresponda.

---

## Integraciones externas

### Servicios de terceros obligatorios
El sistema debe consumir la API RENAP simulada proporcionada por el docente. Además, debe integrar servicios externos al backend para el envío de notificaciones y para la gestión de archivos. La selección de cada solución corresponde al estudiante y debe justificarse mediante un ADR que compare al menos dos alternativas. Se permiten servicios locales en contenedores o proveedores administrados. **No se aceptará sustituir estas integraciones por mensajes en consola o respuestas simuladas en la aplicación durante la demostración.**

### Notificaciones por correo electrónico
Se deben enviar correos a direcciones de prueba al observar, aprobar o rechazar partidos y candidaturas y al confirmar un empadronamiento. Las notificaciones de partidos y candidaturas se envían al correo de la cuenta del representante, y las de empadronamiento, al correo de la cuenta del ciudadano. El mensaje debe indicar el trámite, estado y motivo cuando aplique.

El envío debe realizarse mediante un servicio externo al backend y los mensajes enviados deben poder verificarse durante la demostración. Se debe registrar cada notificación con su destinatario, trámite, estado de envío (`PENDIENTE`, `ENVIADA`, `FALLIDA`), número de intentos y fecha. Un fallo en el envío no debe revertir trámites confirmados. Los reintentos de envío son opcionales.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDIENTE
    PENDIENTE --> ENVIADA : envío exitoso
    PENDIENTE --> FALLIDA : error de envío
    FALLIDA --> PENDIENTE : reintento (opcional)
    ENVIADA --> [*]
```
*Figura 4. Estados de envío de una notificación.*

### Gestión de archivos
Los logotipos, fotografías y documentos deben gestionarse mediante un servicio externo al backend; no se almacenarán en el disco del backend y en la base de datos solo se guardarán referencias y metadatos. Validar tamaño, tipo y autorización de acceso. Los documentos privados no deben estar disponibles públicamente. Demostrar carga, consulta y descarga autorizada.

### Configuración y fallos
La configuración de endpoints y credenciales debe ser externa y distinta por ambiente. No se requiere contratar servicios ni utilizar datos reales. Se debe demostrar un fallo de integración controlado, por ejemplo, mediante los CUI reservados de RENAP: ante un fallo o una demora de RENAP, el sistema debe responder con un error en formato **Problem Details**, dentro de un tiempo máximo de espera configurable y sin registrar operaciones incompletas.

---

## Requisitos técnicos y entrega

### 12. Arquitectura e integraciones
* **Stack base:** Java y Spring Boot, Maven Wrapper y Spring MVC; API REST con OpenAPI/Swagger UI. Referencia del curso: Java 25 LTS y Spring Boot 4.x, sujetos a la combinación de versiones validada por el docente.
* **Arquitectura:** Monolito modular con DDD estratégico (opcional): contextos delimitados representados como módulos, invariantes y límites transaccionales. VSA y REPR dentro de los módulos. API pública de módulos, dependencias acíclicas y prohibición de acceso a repositorios internos ajenos.
* **Persistencia:** PostgreSQL y Flyway. Para el acceso a datos se recomienda Spring Data JPA, el estudiante puede elegir Spring `JdbcClient`; en ambos casos, con consultas parametrizadas. Una base de datos con propiedad por módulo; restricciones de integridad y transacciones locales verificables.
* **Validación y errores:** Jakarta Bean Validation, reglas de negocio y manejo global de excepciones con **Problem Details**.
* **Adaptadores:** Integraciones reales con los servicios descritos en «Integraciones externas»; cada servicio externo se aísla detrás de una interfaz propia (*Adapter*).
* **Seguridad:** Spring Security y JWT Bearer; autorización por rol y recurso, casos `401`/`403`, contraseñas almacenadas con hash (se recomienda hashing adaptativo, como BCrypt o Argon2; como mínimo, un hash como SHA-256) y secretos fuera de Git.
* **Pruebas:**
  * **Unitarias** (JUnit, Mockito y AssertJ): cobertura mínima del **50%** de las líneas de la lógica de negocio, medida con JaCoCo. La lógica de negocio comprende los casos de uso y las reglas de dominio; se excluyen controladores, configuración y DTO. Cada prueba debe verificar resultados o efectos.
  * **De API** (`MockMvc`): validaciones, errores y casos `401`/`403`.
  * **De integración** (Testcontainers con PostgreSQL y Flyway): al menos estas tres:
    1. No se excede la capacidad de una mesa ante empadronamientos concurrentes.
    2. Se acepta una sola papeleta por ciudadano y elección ante solicitudes simultáneas.
    3. Se cumple una restricción de integridad de la base de datos, como la unicidad del nombre o las siglas de un partido.
  * *Nota:* RENAP, correo y almacenamiento pueden sustituirse por dobles de prueba; WireMock es opcional.
* **Observabilidad:** SLF4J/Logback con logs de texto legibles.
* **Contenedores:** `Dockerfile`, `Docker Compose`, redes, volúmenes y configuración externa reproducible. Publicar imagen versionada en Docker Hub y demostrar arranque desde ella.

---

### 13. Entrega
**Fecha de entrega:** 21 de diciembre de 2026 a las 18:00. El proyecto es individual.

#### Repositorio Git
* Código fuente, Maven Wrapper y `README`.
* Configuración de ejemplo sin secretos.
* Migraciones de Flyway y pruebas.
* `Dockerfile` y `Docker Compose`.
* Reporte de cobertura de JaCoCo.
* Imagen etiquetada en Docker Hub.

#### Manual técnico
* Diagrama de arquitectura.
* C4 de contexto y de contenedores; diagramas adicionales cuando sean pertinentes.
* Diagrama de tablas (modelo físico: tablas, columnas, claves y restricciones).
* ADR de límites y ADR de selección de servicios externos.
* Estrategia de integración con RENAP (sección 7): estrategia elegida, duplicados, vigencia, errores de conexión y datos personales.
* Modelo de consistencia y privacidad del voto (sección 8): cómo se garantiza una sola papeleta por ciudadano y cómo se evita relacionar ciudadano y selecciones.

#### Evidencia de funcionamiento
* Colección de peticiones ejecutable (archivos `.http`, Yaak o Postman) organizada por flujo, con variables de entorno sin secretos e incluyendo casos negativos; el `README` debe indicar la herramienta y el orden de ejecución.
* Evidencia de las integraciones: capturas de las notificaciones recibidas y de los archivos en el servicio de almacenamiento, y el registro de notificaciones con su estado.

#### Datos ficticios mínimos
Los datos de demostración deben incluir solicitudes pendientes, observadas y rechazadas, además de los siguientes mínimos:

| Dato | Cantidad |
| :--- | :---: |
| Partidos aprobados | 3 |
| Departamentos con centros | 2 |
| Municipios con centros | 3 |
| Centros | 6 |
| Mesas | 12 |
| Cuentas de ciudadanos registradas | 50 |
| Empadronados | 50 |
| Papeletas aceptadas | 30 |