# Documentos de prueba

Archivos ficticios para subir al servicio con `POST /files` (sesión de ciudadano).
Cada subida devuelve un `id`, que se usa al registrar el partido o la candidatura.

| Archivo | `kind` | Campo donde se usa el `id` |
|---|---|---|
| `logo-partido-*.png` | `LOGO` | `logoFileId` (partido) |
| `documento-partido-*.pdf` | `PARTY_DOC` | `documentFileId` (partido) |
| `foto-presidente-*.jpg`, `foto-alcalde-*.jpg` | `PHOTO` | `photoFileId` (candidatura) |
| `documento-presidente-*.pdf`, `documento-alcalde-*.pdf` | `LEGAL_DOC` | `legalDocFileId` (candidatura) |

Los archivos debe subirlos el mismo ciudadano que registra el partido o la candidatura.
Límites: imágenes PNG o JPEG de hasta 2 MB; PDF de hasta 5 MB.
