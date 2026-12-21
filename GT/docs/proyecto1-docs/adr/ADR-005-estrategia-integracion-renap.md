# ADR-005 · Estrategia de integración con RENAP

- **Estado:** Propuesto · **Fecha:** 2026-12-15

## Contexto
RENAP simulado: REST autenticado, Problem Details, fallos/demoras aleatorios y CUI reservados con fallos deterministas. Hay que elegir entre consulta bajo demanda, migración, sincronización o híbrida, para ciudadanos y catálogos.

## Alternativas
1. **Solo bajo demanda**: datos siempre frescos; depende de la disponibilidad en cada lectura (incluidos catálogos).
2. **Migración/sincronización masiva de ciudadanos**: lecturas rápidas, pero duplica datos personales, requiere vigilar vigencia, y no es necesaria.
3. **Híbrida** *(elegida)*: catálogos sincronizados; ciudadanos bajo demanda; snapshot mínimo al empadronar.

## Decisión
Estrategia híbrida (ver `09-integraciones-externas.md`): catálogos locales con `synced_at` y refresco; ciudadanos consultados bajo demanda; snapshot (municipio, departamento, habilitación) en `registration`. Timeouts configurables, errores mapeados a Problem Details, sin escritura parcial; no se persisten nombres; CUI enmascarado en logs.

## Consecuencias
- (+) Mínimo dato personal almacenado; resiliencia en catálogos; cumplimiento de "no registrar operaciones incompletas".
- (−) Cada operación que valide ciudadanos depende de RENAP en ese momento → mitigado con timeout, reintento acotado y mensajes claros.
