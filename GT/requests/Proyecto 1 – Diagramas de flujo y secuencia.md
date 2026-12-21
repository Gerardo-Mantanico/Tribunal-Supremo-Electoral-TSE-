**Universidad de San Carlos de Guatemala** **Facultad de Ingeniería · Escuela de Ciencias y Sistemas**

# Proyecto 1 – Sistema electoral TSE: diagramas de flujo y secuencia para pruebas

Cada diagrama trae debajo los casos de prueba (positivos y negativos) que salen de él. Sirven para armar la colección de peticiones (.http, Yaak o Postman) y las pruebas de MockMvc e integración.

---

## 1. Flujo general: estados de la elección

```mermaid
flowchart TD
    A["CONFIGURACION<br/>partidos, candidaturas, centros y mesas"] -->|"programar: venció límite de candidaturas + condiciones"| B["PROGRAMADA<br/>empadronamiento, papeleta congelada"]
    B -->|"abrir: now >= inicio jornada"| C["ABIERTA<br/>votación y participación"]
    C -->|"cerrar: now >= cierre jornada + escrutinio automático"| D["CERRADA<br/>resultados SIN_PUBLICAR"]
    D -->|"publicar preliminares"| E["CERRADA<br/>resultados PRELIMINAR"]
    E -->|"publicar definitivos"| F["PUBLICADA<br/>resultados DEFINITIVO"]
```

**Pruebas**

- Programar sin presidencial aprobada → rechazo.
- Programar con un municipio con centros pero sin alcaldía aprobada → rechazo.
- Programar con un centro sin mesas → rechazo.
- Programar antes del límite de candidaturas → rechazo.
- Abrir antes del inicio de jornada → rechazo. Cerrar antes del cierre → rechazo.
- Publicar definitivos sin haber publicado preliminares → rechazo.
- Crear una segunda elección mientras existe una no PUBLICADA → rechazo.
- Cada operación de la tabla del enunciado fuera de su estado → rechazo (matriz estado × operación).

---

## 2. Flujo de revisión de partidos y candidaturas

```mermaid
flowchart TD
    S(("inicio")) -->|"representante registra dentro del plazo"| P["PENDIENTE"]
    P -->|"revisor aprueba"| AP["APROBADO (final)"]
    P -->|"revisor observa, motivo obligatorio"| O["OBSERVADO"]
    P -->|"revisor rechaza, motivo obligatorio"| R["RECHAZADO (final)"]
    O -->|"representante corrige y reenvía dentro del plazo"| P
    O -.->|"vence el plazo: se queda así y no participa"| O
```

**Pruebas**

- Observar o rechazar sin motivo → 400.
- Editar una solicitud en PENDIENTE, APROBADO o RECHAZADO → rechazo.
- Reenviar una solicitud observada fuera de plazo → rechazo.
- Revisar con la elección fuera de CONFIGURACION → rechazo.
- Un revisor intenta revisar algo ya APROBADO → rechazo.
- Cada transición deja una fila en el historial (estado anterior, nuevo, motivo, fecha, usuario) y se envía correo.

---

## 3. Secuencia: autorregistro e inicio de sesión del ciudadano

```mermaid
sequenceDiagram
    actor C as Ciudadano
    participant API as Backend (módulo Identidad)
    participant R as RENAP simulado
    participant DB as PostgreSQL

    C->>API: POST /auth/registro (CUI, correo, contraseña)
    API->>DB: ¿existe cuenta con ese CUI?
    DB-->>API: no
    API->>R: GET /ciudadanos/{cui}
    alt RENAP responde y está habilitado
        R-->>API: 200 ciudadano habilitado
        API->>DB: INSERT cuenta (hash de contraseña)
        API-->>C: 201 Created
    else CUI no existe o no habilitado
        R-->>API: 404 o habilitado=false
        API-->>C: 4xx Problem Details
    else timeout o error 5xx (CUI reservado)
        R--xAPI: fallo o demora
        API-->>C: 502/503/504 Problem Details, sin insertar nada
    end
    C->>API: POST /auth/login (CUI, contraseña)
    API->>DB: buscar cuenta y comparar hash
    API-->>C: 200 JWT
```

**Pruebas**

- Registro feliz, CUI duplicado (409), CUI inexistente, CUI no habilitado.
- CUI reservado de RENAP con fallo → Problem Details y la cuenta no queda creada.
- Demora mayor al timeout configurable → error dentro del tiempo máximo.
- Login con contraseña incorrecta → 401. Endpoint protegido sin token → 401, con rol equivocado → 403.

---

## 4. Secuencia: registro de partido con archivos

```mermaid
sequenceDiagram
    actor Rep as Ciudadano (representante)
    participant API as Backend (módulo Partidos)
    participant S as Almacenamiento externo
    participant DB as PostgreSQL

    Rep->>API: POST /partidos (datos + logotipo + PDF) con JWT
    API->>API: validar elección CONFIGURACION y plazo
    API->>API: validar tamaño y tipo (PNG/JPEG 2 MB, PDF 5 MB)
    API->>DB: ¿nombre o siglas activos repetidos? ¿ya representa otro partido?
    alt validaciones correctas
        API->>S: subir logotipo (público al aprobarse) y PDF (privado)
        S-->>API: referencias
        API->>DB: INSERT partido PENDIENTE + metadatos + historial
        API-->>Rep: 201 Created
    else falla alguna regla
        API-->>Rep: 400/409/422 Problem Details
    end
```

**Pruebas**

- Nombre repetido con distinto uso de mayúsculas o espacios → 409 (también en la restricción de la BD).
- Siglas repetidas, más de 10 caracteres, nombre de más de 100.
- Teléfono que no sea de 8 dígitos.
- Logotipo de 3 MB, o tipo GIF; PDF de 6 MB.
- Registrar después del límite o con la elección fuera de CONFIGURACION.
- Mismo ciudadano registrando un segundo partido activo → rechazo; tras un RECHAZADO sí puede.
- Descarga del PDF privado: representante dueño, revisor y admin → 200. Otro ciudadano → 403. Sin autenticar → 401. Logotipo público solo si está aprobado.

---

## 5. Secuencia: revisión y notificación

```mermaid
sequenceDiagram
    actor Rev as Revisor
    participant API as Backend (módulo Revisiones)
    participant DB as PostgreSQL
    participant N as Servicio de correo externo
    actor Rep as Representante

    Rev->>API: PATCH /partidos/{id}/revision (estado, motivo)
    API->>DB: BEGIN
    API->>DB: validar transición y actualizar estado
    API->>DB: INSERT historial y notificación PENDIENTE
    API->>DB: COMMIT
    API->>N: enviar correo al representante
    alt envío correcto
        N-->>API: OK
        API->>DB: notificación ENVIADA (intentos+1)
        N-->>Rep: correo con trámite, estado y motivo
    else falla el envío
        N--xAPI: error
        API->>DB: notificación FALLIDA (intentos+1)
    end
    API-->>Rev: 200 (la revisión se mantiene aunque el correo falle)
```

**Pruebas**

- Apagar el servicio de correo y revisar: la revisión queda confirmada, notificación en FALLIDA.
- Verificar el correo recibido (captura para la evidencia).
- Revisar con rol CIUDADANO → 403.

---

## 6. Secuencia: empadronamiento (transacción y concurrencia)

```mermaid
sequenceDiagram
    actor C as Ciudadano
    participant API as Backend (módulo Padrón)
    participant R as RENAP simulado
    participant DB as PostgreSQL
    participant N as Servicio de correo externo

    C->>API: POST /elecciones/{cod}/empadronamiento con JWT
    API->>API: validar PROGRAMADA y antes del límite
    API->>R: GET /ciudadanos/{cui}
    R-->>API: habilitado, fecha nacimiento, municipio
    API->>API: validar mayoría de edad al inicio de la jornada
    API->>DB: BEGIN
    API->>DB: UPDATE mesa SET ocupados = ocupados + 1 WHERE capacidad > ocupados (municipio)
    alt hay lugar
        API->>DB: INSERT empadronamiento (único por elección y ciudadano)
        API->>DB: COMMIT
        API->>N: correo con centro y mesa
        API-->>C: 201 centro y mesa asignados
    else sin capacidad o ya empadronado
        API->>DB: ROLLBACK
        API-->>C: 409/422 Problem Details con el motivo
    end
```

**Pruebas**

- Feliz: queda registrado y llega el correo.
- Menor de 18 años al inicio de la jornada (caso borde: cumple años el mismo día).
- Ciudadano no habilitado, empadronarse dos veces, fuera de plazo, elección fuera de PROGRAMADA.
- Municipio sin mesas disponibles → respuesta con motivo y nada registrado.
- RENAP caído → Problem Details y nada registrado.
- **Integración (Testcontainers):** mesa con capacidad 2 y 10 hilos simultáneos → exactamente 2 exitosos y ocupación = 2.
- Rollback: si el INSERT del padrón falla, la ocupación de la mesa no sube.

---

## 7. Secuencia: emisión del voto (consistencia y privacidad)

```mermaid
sequenceDiagram
    actor C as Ciudadano
    participant API as Backend (módulo Votación)
    participant DB as PostgreSQL

    C->>API: GET /papeleta con JWT
    API->>DB: validar empadronamiento y obtener municipio
    API-->>C: candidaturas presidenciales + alcaldía del municipio
    C->>API: POST /votos (una opción por cargo o blanco)
    API->>API: validar ABIERTA, antes del cierre, un cargo cubierto cada uno
    API->>DB: BEGIN
    API->>DB: INSERT participacion (elección, ciudadano, mesa) UNIQUE
    API->>DB: INSERT papeleta_emitida (UUID aleatorio, elección, municipio) + selecciones
    alt ambos correctos
        API->>DB: COMMIT
        API-->>C: 201 voto registrado
    else ya votó (violación de unicidad)
        API->>DB: ROLLBACK
        API-->>C: 409 el ciudadano ya votó
    end
```

**Pruebas**

- Feliz y verificar que participación y papeleta existen por separado.
- Papeleta sin un cargo → rechazo. Candidatura que no es de su papeleta (alcaldía de otro municipio) → rechazo.
- Voto en blanco en ambos cargos → aceptado.
- Elección en PROGRAMADA o CERRADA → rechazo. Ciudadano no empadronado → 403.
- Segundo envío o reintento → 409.
- **Integración:** mismo ciudadano con varias solicitudes simultáneas → una sola papeleta aceptada y el resto 409.
- Privacidad: revisar tablas, logs, eventos y correos; ninguna fila de papeleta ni selección referencia al ciudadano ni a la mesa.

---

## 8. Secuencia: cierre, escrutinio y publicación

```mermaid
sequenceDiagram
    actor A as Administrador
    actor P as Público
    participant API as Backend (módulo Resultados)
    participant DB as PostgreSQL

    A->>API: POST /elecciones/{cod}/cerrar
    API->>API: validar now >= cierre de jornada
    API->>DB: estado CERRADA y consolidar votos por cargo, candidatura y ámbito
    API-->>A: 200 resultados SIN_PUBLICAR
    P->>API: GET /participacion (sin autenticar)
    API-->>P: totales y porcentajes, sin resultados por candidato
    A->>API: POST /resultados/preliminares
    API->>DB: estado PRELIMINAR
    P->>API: GET /resultados/preliminares
    API-->>P: 200 resultados
    A->>API: POST /resultados/definitivos
    API->>DB: estado DEFINITIVO y elección PUBLICADA
    P->>API: GET /resultados/definitivos (Accept: application/json o application/pdf)
    API-->>P: JSON o PDF
```

**Pruebas**

- Participación anónima desde ABIERTA; resultados por candidato antes de publicar preliminares → rechazo.
- Cuadrar totales: suma de votos por candidatura + blancos = papeletas aceptadas del ámbito.
- Porcentajes con 2 decimales calculados sobre papeletas aceptadas, incluidos blancos.
- Presidencia por nivel nacional, departamental y municipal; alcaldía solo municipal.
- Definitivos con Accept JSON y con PDF; con otro tipo → 406.
- Un ciudadano o revisor intentando publicar → 403.

---

## 9. Flujo: manejo de fallos de RENAP

```mermaid
flowchart TD
    A["Llega operación que requiere RENAP"] --> B["Llamar a RENAP con timeout configurable"]
    B --> C{"Respuesta"}
    C -->|"200 válido"| D["Continuar con la operación"]
    C -->|"404 o no habilitado"| E["Error de negocio con Problem Details"]
    C -->|"5xx, timeout o error de red"| F["Error de integración 502/503/504 con Problem Details"]
    E --> G["No se registra nada"]
    F --> G
```

**Pruebas:** un CUI reservado por cada tipo de fallo, y comprobar en BD que no quedaron registros incompletos.

---

## Orden sugerido para la colección de peticiones

1. Login de admin y revisor precargados.
2. Crear elección y centros/mesas.
3. Registro de ciudadanos (feliz y negativos).
4. Partidos y candidaturas → revisión (aprobar, observar, rechazar).
5. Programar (con y sin condiciones).
6. Empadronamiento.
7. Abrir → votar → participación pública.
8. Cerrar → preliminares → definitivos (JSON y PDF).

---

*Luis Gerardo Marcelino Tax Mantanico · Carnet 201930539*