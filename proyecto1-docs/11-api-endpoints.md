# 11 · Borrador de endpoints REST

Prefijo `/api`. Auth: `P` = público, `C` = ciudadano, `R` = representante (ciudadano dueño del partido), `V` = revisor, `A` = admin. Errores siempre en Problem Details.

## Formato de errores

Todos los errores usan `application/problem+json` conforme a RFC 9457. La
respuesta incluye `type`, `title`, `status`, `detail`, `instance` y `traceId`.
Los errores de validación incluyen además `errors`, con el campo y el motivo:

```json
{
  "type": "urn:tse:problem:400",
  "title": "Validation failed",
  "status": 400,
  "detail": "Uno o más campos no son válidos",
  "instance": "/api/v1/auth/register",
  "traceId": "b7c3c5c7-1ca2-4e55-b5b7-8d4a51f5a1db",
  "errors": [
    { "field": "email", "message": "must be a well-formed email address" }
  ]
}
```

Los conflictos de unicidad responden `409 Conflict`. Usa `traceId` para buscar
el error correspondiente en los logs del backend.

Las secciones siguientes agrupan capacidades internas bajo los **cuatro módulos
de negocio**. Los nombres entre paréntesis describen paquetes de funcionalidad,
no módulos adicionales. `files` y `notifications` son endpoints de soporte.

## electorado (capacidad `identity`)
| Método | Ruta | Auth | UC |
|---|---|---|---|
| POST | `/api/auth/register` | P | UC-01 |
| POST | `/api/auth/login` | P | UC-02 |

## gestion-electoral (capacidad `elections`)
| Método | Ruta | Auth | UC |
|---|---|---|---|
| POST | `/api/elections` | A | UC-04 |
| PUT | `/api/elections/{code}/dates` | A | UC-05 |
| GET | `/api/elections/{code}` | A (resumen público en `/api/public/elections/current`) | RF-17 |
| POST | `/api/elections/{code}/schedule` | A | UC-06 |
| POST | `/api/elections/{code}/open` | A | UC-07 |
| POST | `/api/elections/{code}/close` | A | UC-08 |

### Capacidad `venues`
| Método | Ruta | Auth | UC |
|---|---|---|---|
| POST/PUT/DELETE | `/api/elections/{code}/centers[/{centerCode}]` | A | UC-11 |
| POST/PUT/DELETE | `/api/elections/{code}/centers/{centerCode}/tables[/{tableCode}]` | A | UC-12 |
| GET | `/api/elections/{code}/centers` (filtros depto/municipio, paginado) | A | UC-13 |
| GET | `/api/elections/{code}/tables/availability` | A | UC-13 |

### Capacidad `parties`
| Método | Ruta | Auth | UC |
|---|---|---|---|
| POST | `/api/elections/{code}/parties` (multipart: data, logo, document) | C | UC-14 |
| PUT | `/api/parties/{id}` (multipart, solo OBSERVADO) | R | UC-15 |
| GET | `/api/parties?electionCode&status&page&size` | R/V/A (propios o todos) | UC-20 |
| GET | `/api/parties/{id}` + historial | R/V/A | UC-19 |
| POST | `/api/parties/{id}/review` `{decision, reason}` | V | UC-18 |
| GET | `/api/public/elections/{code}/parties` (solo aprobados) | P | UC-20 |

### Capacidad `candidacies`
| Método | Ruta | Auth | UC |
|---|---|---|---|
| POST | `/api/elections/{code}/candidacies` (multipart) | R | UC-16 |
| PUT | `/api/candidacies/{id}` | R | UC-17 |
| GET | `/api/candidacies?electionCode&status&position&municipality` | R/V/A | UC-20 |
| GET | `/api/candidacies/{id}` + historial | R/V/A | UC-19 |
| POST | `/api/candidacies/{id}/review` | V | UC-18 |
| GET | `/api/public/elections/{code}/candidacies` | P | UC-20 |

## platform (soporte técnico: `files`)
| Método | Ruta | Auth | UC |
|---|---|---|---|
| GET | `/api/files/{id}` | Según visibilidad (público aprobado / privado autorizado) | UC-27 |

## electorado (capacidad `registration`)
| Método | Ruta | Auth | UC |
|---|---|---|---|
| POST | `/api/elections/{code}/registration` | C | UC-21 |
| GET | `/api/elections/{code}/registration/me` | C | UC-22 |
| GET | `/api/elections/{code}/voters` (filtros, paginado) | A | UC-29 |
| GET | `/api/elections/{code}/occupancy?department&municipality&center&table` | A | UC-13/29 |

## voting
| Método | Ruta | Auth | UC |
|---|---|---|---|
| GET | `/api/elections/{code}/ballot` | C (empadronado) | UC-23 |
| POST | `/api/elections/{code}/vote` `{selections:[{position, candidacyId|blank}]}` | C (empadronado) | UC-24 |

## results
| Método | Ruta | Auth | UC |
|---|---|---|---|
| GET | `/api/public/elections/{code}/participation?level=NACIONAL|DEPARTAMENTAL|MUNICIPAL&code=` | P | UC-25 |
| POST | `/api/elections/{code}/results/preliminary/publish` | A | UC-09 |
| GET | `/api/public/elections/{code}/results/preliminary` | P (tras publicar) | UC-26 |
| POST | `/api/elections/{code}/results/final/publish` | A | UC-10 |
| GET | `/api/public/elections/{code}/results/final` (`Accept: application/json` \| `application/pdf`) | P | UC-26 |

## platform (soporte técnico: `notifications`, consulta de apoyo para la demo)
| Método | Ruta | Auth |
|---|---|---|
| GET | `/api/notifications?status&process` | A |

## Convenciones
- IDs de recursos: UUID. Fechas: ISO-8601 con offset (`2027-06-20T07:00:00-06:00`).
- Paginación: `page`, `size`, respuesta `{content, page, size, totalElements}`.
- Códigos usados: 200, 201, 204, 400, 401, 403, 404, 409, 413, 415, 422, 503/504.
- Swagger UI en `/swagger-ui.html`; contrato en `/v3/api-docs`.
