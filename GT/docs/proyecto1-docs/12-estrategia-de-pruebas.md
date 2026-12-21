# 12 · Estrategia de pruebas

## 12.1 Pirámide

| Nivel | Herramientas | Qué cubre | Meta |
|---|---|---|---|
| Unitarias | JUnit 5, Mockito, AssertJ | Dominio (`Election`, `Party`, `VoterRegistration`, `Ballot`) y UseCases con puertos mockeados | **≥ 50 %** de líneas de lógica de negocio (apuntar a 70 %) |
| API | `@WebMvcTest` / MockMvc + `spring-security-test` | Validaciones (400), errores (404/409/422), 401/403, formatos Problem Details | Todos los endpoints con ≥1 caso negativo |
| Integración | Testcontainers (PostgreSQL) + Flyway real | Concurrencia, restricciones de BD, transacciones | Las 3 obligatorias + extras |
| Arquitectura | ArchUnit / Spring Modulith | Exactamente cuatro módulos, dependencias acíclicas solo por `core.moduleapi`, sin acceso a internals y dominio puro | 1 clase de test |

## 12.2 Pruebas de integración obligatorias

1. **Capacidad de mesa:** mesa de capacidad 5, 20 ciudadanos simultáneos (`ExecutorService` + `CountDownLatch`) → 5 éxitos, 15 rechazos, `occupied = 5`, 5 filas en `voter_registration`.
2. **Una papeleta por ciudadano:** 10 envíos concurrentes del **mismo** ciudadano → 1 éxito (201), 9 × 409; 1 fila en `participation`, 1 en `ballot`.
3. **Restricción de integridad:** registrar dos partidos con mismo nombre (variando mayúsculas y espacios) → la 2.ª viola `uq_party_name`; la prueba golpea el repositorio/UseCase real contra Postgres.

Extras recomendados: unicidad de siglas y representante; candidatura duplicada del mismo ciudadano; índice de elección única; `CHECK` de fechas; atomicidad de empadronamiento (si el insert falla, `occupied` no cambia).

## 12.3 Dobles de prueba
- `CitizenRegistry`, `MailSender`, `FileStoragePort` → *fakes* en memoria o Mockito; WireMock opcional para probar timeouts y Problem Details de RENAP.
- `Clock` fijo (`Clock.fixed(...)`) para transiciones y plazos.

## 12.4 JaCoCo
- Plugin en `pom.xml`, reporte en `target/site/jacoco/index.html`.
- `jacoco:check` con regla de 0.50 sobre `LINE`, **incluyendo** `**/domain/**` y `**/usecases/**/*UseCase*`; **excluyendo** `**/*Endpoint*`, `**/*Request*`, `**/*Response*`, `**/configuration/**`, `**/infrastructure/**`, `**/*Application*`.
- Versionar el reporte (HTML o resumen) en el repositorio como piden los entregables.

## 12.5 Calidad de cada prueba
Cada prueba debe **verificar resultados o efectos** (estado final, excepciones concretas, interacciones relevantes); evitar tests que solo ejecutan código sin aserciones.

## 12.6 Casos negativos mínimos por área

| Área | Casos |
|---|---|
| Auth | login incorrecto; sin token → 401; ciudadano en endpoint admin → 403; representante accediendo partido ajeno → 403 |
| Elección | fechas desordenadas; segunda elección activa; programar sin candidaturas; abrir antes de hora; cerrar antes de hora |
| Partidos | nombre/siglas duplicados; 2.º partido del mismo representante; fuera de plazo; logo > 2 MB; PDF falso (extensión .pdf con contenido PNG) |
| Candidaturas | partido no aprobado; menor de 18; candidato = representante; presidencia con municipio; alcaldía sin municipio o sin centros |
| Revisión | observar sin motivo; revisar APROBADO; editar PENDIENTE |
| Empadronamiento | fuera de plazo; ya empadronado; sin cupo; RENAP caído (CUI reservado); inhabilitado |
| Voto | cargo omitido; candidatura de otro municipio; segunda papeleta (409); elección no abierta |
| Resultados | participación sin autenticar OK; resultados definitivos antes de PUBLICADA; PDF con `Accept` correcto |
