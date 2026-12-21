# 01 · Contexto y alcance

## Problema
El Tribunal Supremo Electoral (TSE, institución ficticia) necesita un sistema que centralice:

- Inscripción de organizaciones políticas (partidos).
- Registro y aprobación de candidaturas.
- Empadronamiento de ciudadanos.
- Preparación de centros y mesas electorales.
- Emisión de votos.
- Publicación de resultados.

Los ciudadanos deben poder consultar el proceso y el avance de la jornada.

## Alcance
- **Solo backend.** Es una simulación académica inspirada en las elecciones 2027.
- Las reglas del enunciado **prevalecen** sobre la normativa real.
- Un servicio independiente (RENAP simulado, API del docente) provee los datos de ciudadanos.
- Se integran servicios externos para **notificaciones por correo** y **gestión de archivos**.
- Arquitectura obligatoria: **monolito modular**.

## Actores

| Actor | Origen | Responsabilidad principal |
|---|---|---|
| Administrador electoral | Precargado (config/env o BD) | Elecciones, calendario, centros, mesas, transiciones, publicación, reportes |
| Revisor electoral | Precargado | Aprobar / observar / rechazar partidos y candidaturas |
| Ciudadano | Autorregistro (CUI + correo + contraseña) | Empadronarse, ver su asignación y papeleta, votar |
| Representante de partido | Es el ciudadano que registra un partido (rol derivado, **no** se asigna manualmente) | Registrar y dar seguimiento a su partido y candidaturas |
| Público anónimo | Sin cuenta | Consultar partidos/candidaturas aprobados, participación y resultados publicados |
| RENAP simulado | Sistema externo | Fuente de datos de ciudadanos y catálogos territoriales |

## Glosario

- **CUI**: Código Único de Identificación del ciudadano.
- **Empadronarse**: inscribirse en el padrón de una elección; implica asignación de mesa.
- **Papeleta**: boleta con las candidaturas presidenciales y las de alcaldía del municipio asignado.
- **Participación**: registro de *quién* votó (sin qué votó).
- **Papeleta emitida**: registro de *qué* se votó (sin quién).
- **Escrutinio**: consolidación automática de votos al cerrar la elección.
- **Activo** (partido/candidatura): no está en estado RECHAZADO.
- **Zona horaria**: toda fecha/hora del sistema se interpreta en hora de Guatemala (UTC−6).

## Fuera de alcance
- Frontend.
- Módulo de gestión de usuarios (admin y revisores se precargan).
- Cancelar elecciones, partidos o candidaturas.
- Verificación del correo del ciudadano.
- Otros requisitos de elegibilidad del candidato (solo existencia/habilitación en RENAP, edad ≥ 18 y reglas indicadas).
- Voto nulo (no existe).
- Idempotencia del voto (los reintentos se rechazan con 409).
- Reintentos de envío de correo (opcionales).
