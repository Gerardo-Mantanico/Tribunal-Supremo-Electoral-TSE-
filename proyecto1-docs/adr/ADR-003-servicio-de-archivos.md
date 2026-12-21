# ADR-003 · Selección del servicio de gestión de archivos

- **Estado:** Aceptado · **Fecha:** 2026-12-15

## Contexto
Logotipos, fotografías (públicos tras aprobación) y documentos PDF (privados) deben estar en un servicio **externo al backend**; en BD solo referencias/metadatos; validar tamaño, tipo y autorización; demostrar carga, consulta y descarga autorizada.

## Alternativas

| Criterio | **MinIO** (S3 compatible, contenedor) | **AWS S3** | **Cloudinary / Supabase Storage** |
|---|---|---|---|
| Costo | Gratis | Requiere cuenta (capa gratuita) | Plan gratuito |
| Reproducible en Compose | Sí | No | No |
| API | S3 estándar | S3 estándar | Propietaria |
| Control de acceso público/privado | Políticas de bucket + URLs prefirmadas | Igual | Distinto por proveedor |
| Consola para evidencia | Consola web integrada | Consola AWS | Panel del proveedor |
| Acoplamiento | Bajo (S3 es estándar → migrable a S3) | Bajo | Alto |
| Secretos | Credenciales locales de demo | Credenciales reales | API keys |

## Decisión
**MinIO** con su SDK Java compatible con S3 detrás del puerto `FileStoragePort`. El backend autoriza cada descarga y entrega el contenido como *stream*. Logos/fotos solo se sirven públicamente cuando la solicitud asociada está APROBADA. Los documentos permanecen privados. El tipo de almacenamiento, endpoint, bucket y credenciales se configuran por ambiente.

## Consecuencias
- (+) Reproducible, evidencia clara, API estándar.
- (−) Requiere contenedor adicional e inicialización del bucket.
- La aplicación inicializa el bucket si no existe; valida tipo por contenido y tamaño antes de subir. Si falla el guardado de metadatos, intenta eliminar el objeto subido.
