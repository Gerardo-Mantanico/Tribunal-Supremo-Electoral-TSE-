# 09 · Integraciones externas

Las integraciones se aíslan tras **puertos** definidos por la capacidad que las necesita y adaptadores en `platform` o en la infraestructura del módulo. El dominio nunca conoce HTTP, SMTP ni S3. RENAP es una capacidad interna de `electorado`; correo y almacenamiento son adaptadores técnicos, no módulos de negocio.

```
domain/application ──▶ CitizenRegistry (puerto)  ◀── RenapRestAdapter (RestClient)
                  ──▶ MailSender (puerto)        ◀── SmtpMailSenderAdapter (JavaMail → Mailpit)
                  ──▶ FileStoragePort (puerto)   ◀── S3FileStorageAdapter (AWS SDK → MinIO)
```

## 9.1 RENAP simulado (sección 7)

**Datos que ofrece:** ciudadanos (CUI, nombres, apellidos, fecha de nacimiento, depto/municipio de residencia, habilitación, última actualización) y catálogos de departamentos/municipios. Autenticado, errores en Problem Details, con **fallos y demoras aleatorios** y **CUI reservados** con fallos deterministas. Contrato OpenAPI, URL y credenciales las entrega el docente.

### Estrategia propuesta: **híbrida**

| Dato | Estrategia | Justificación |
|---|---|---|
| Catálogos territoriales (departamentos, municipios) | **Sincronización al arrancar + refresco programado/bajo demanda**, copia local en `renap.department/municipality` | Datos pequeños y casi estáticos; se necesitan para validar centros, agrupar resultados por departamento y no depender de RENAP en cada lectura |
| Ciudadanos (registro, candidatura, empadronamiento) | **Consulta bajo demanda** por CUI en el momento de la operación | La habilitación y el municipio deben ser vigentes al validar; no se requiere importación masiva |
| Resultado verificado al empadronar | Se **guarda snapshot mínimo** (municipio, depto, habilitación verificada) en `registration` | Exigido: "se conservan para toda la elección"; evita re-consultar y protege ante cambios posteriores |

### Preguntas que debe responder el manual técnico

- **Duplicados:** no se replica la base de ciudadanos; claves naturales (`cui`) con `UNIQUE`/PK; el snapshot se hace `upsert` por CUI; catálogos con `INSERT ... ON CONFLICT (code) DO UPDATE`.
- **Vigencia:** consulta bajo demanda = dato fresco; catálogos con `synced_at` y refresco por TTL (p. ej. 24 h) o comparando `fecha de última actualización`. Caché de ciudadano (si se usa) con TTL corto (minutos) y **nunca** para decisiones de habilitación sin revalidar en el empadronamiento.
- **Errores de conexión:** `RestClient` con *connect/read timeout* configurables (`renap.timeout.connect/read`); mapeo de errores RENAP (Problem Details) a excepciones propias (`RenapUnavailableException`, `CitizenNotFoundException`); respuesta de **nuestra** API en Problem Details (503/504); **la transacción se aborta antes de escribir nada** (consultar RENAP **antes** de abrir/escribir la transacción o dentro y hacer rollback). Opcional: reintento acotado con backoff para fallos 5xx transitorios y *circuit breaker*.
- **Datos personales:** guardar solo lo necesario (CUI, fecha de nacimiento si se cachea, municipio, habilitación); **no persistir nombres**; no registrar PII en logs (enmascarar CUI: `*****1234`); acceso al padrón solo admin; credenciales RENAP por variable de entorno; TLS.

### Reglas de integración
- **Edad ≥ 18** se calcula contra `voting_start` de la elección, **no** contra hoy.
- Zona horaria: las fechas de RENAP "siguen lo indicado en su contrato" → confirmar en el OpenAPI si son UTC o locales antes de comparar.
- Demostrar fallo controlado con un CUI reservado: respuesta Problem Details, dentro del timeout, sin filas parciales.

## 9.2 Correo electrónico

**Servicio externo al backend**, verificable en la demo. Opciones (comparar en ADR-002): **Mailpit/MailHog en contenedor (SMTP local + UI web)**, Mailtrap (sandbox administrado), SendGrid/SES (administrados).

- Puerto `MailSender.send(to, subject, body)`.
- Eventos que disparan correo: `PartyReviewed`, `CandidacyReviewed` (aprobar/observar/rechazar → correo del **representante**), `VoterRegistered` (→ correo del **ciudadano**: centro y mesa; **sin** preferencias de voto).
- Contenido: trámite, estado, motivo si aplica.
- Flujo: `@TransactionalEventListener(AFTER_COMMIT)` → crea `notification` (PENDIENTE) en transacción propia (`REQUIRES_NEW`) → envía (idealmente `@Async`) → ENVIADA/FALLIDA, `attempts++`. Excepciones del envío **se capturan** y nunca se propagan al trámite.
- Estados: PENDIENTE → ENVIADA | FALLIDA (reintento opcional FALLIDA → PENDIENTE con un `@Scheduled`).

> Pequeño riesgo: si la app muere entre commit y creación de la notificación se pierde el aviso. Para evitarlo, crear el registro PENDIENTE **dentro** de la transacción del trámite (mismo commit) y solo **enviar** después del commit. Es una versión ligera de *outbox*.

## 9.3 Gestión de archivos

**Servicio externo**; en BD solo referencia y metadatos. Opciones (ADR-003): **MinIO** (S3 compatible, contenedor), AWS S3, Cloudinary, Supabase Storage.

- Validaciones **antes** de subir: tamaño (logo/foto ≤ 2 MB; PDF ≤ 5 MB), tipo por **contenido** (magic bytes: PNG `89 50 4E 47`, JPEG `FF D8 FF`, PDF `%PDF`), no solo por extensión o `Content-Type` declarado.
- Dos visibilidades:
  - `PUBLIC`: logotipo y fotografía, **accesibles públicamente solo tras la aprobación**.
  - `PRIVATE`: documentación y documento legal, siempre privados.
- Estrategia de acceso recomendada (más simple y segura): bucket **privado único**; el backend expone `GET /api/files/{id}` que autoriza y responde con **redirección 302 a URL prefirmada de corta duración** (o *stream*). Para público aprobado, el endpoint no exige autenticación pero verifica `status = APROBADO`.
- Subida y consistencia: subir al storage primero y guardar metadatos en la transacción; si la transacción falla, **borrar el objeto** (compensación) o dejar un job de limpieza de huérfanos.
- Autorización de descarga privada: dueño (representante), revisores y admin (`FileAccessApi.canDownload`).
- **Demo:** captura de la consola MinIO con objetos, carga, consulta y descarga autorizada (y 403/401 al intentar sin permiso).
