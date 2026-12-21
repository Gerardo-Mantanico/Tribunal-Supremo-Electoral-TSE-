# 04 · Requerimientos no funcionales

## Arquitectura
| ID | Requerimiento |
|---|---|
| RNF-01 | Java + Spring Boot, Maven Wrapper, Spring MVC (referencia: Java 25 LTS y Spring Boot 4.x, sujeto a validación del docente). |
| RNF-02 | Monolito modular con exactamente cuatro módulos de negocio (`gestion`, `electorado`, `voting`, `results`); API pública por módulo, dependencias acíclicas y sin acceso a internals de otro módulo. |
| RNF-03 | VSA y REPR dentro de cada módulo y sus capacidades internas; Clean Architecture como regla de dependencias. |
| RNF-04 | DDD: límites de contexto en los cuatro módulos, capacidades internas cohesionadas e invariantes y límites transaccionales por agregado. |
| RNF-05 | Cada servicio externo (RENAP, correo, archivos) aislado tras una interfaz propia (Adapter / puerto). |

## Datos
| ID | Requerimiento |
|---|---|
| RNF-06 | PostgreSQL + Flyway. |
| RNF-07 | Spring Data JPA (recomendado) o JdbcClient; siempre consultas parametrizadas. |
| RNF-08 | Una base de datos PostgreSQL; propiedad de datos por los cuatro módulos. Se permiten esquemas internos por capacidad, sin llaves foráneas entre esquemas; restricciones de integridad y transacciones verificables. |

## Validación y errores
| ID | Requerimiento |
|---|---|
| RNF-09 | Jakarta Bean Validation + reglas de negocio. |
| RNF-10 | Manejo global de excepciones con Problem Details (RFC 9457). |

## Seguridad
| ID | Requerimiento |
|---|---|
| RNF-11 | Spring Security + JWT Bearer. |
| RNF-12 | Autorización por rol y recurso; respuestas 401/403 correctas. |
| RNF-13 | Contraseñas con hash adaptativo (BCrypt/Argon2). |
| RNF-14 | Secretos fuera de Git; credenciales externas por variables de entorno. |
| RNF-15 | Protección de datos personales (RENAP): minimizar lo almacenado, no loguear PII, no exponer datos del padrón salvo al admin. |
| RNF-16 | Privacidad del voto: ningún artefacto relaciona ciudadano con selecciones. |

## Calidad
| ID | Requerimiento |
|---|---|
| RNF-17 | Pruebas unitarias (JUnit, Mockito, AssertJ) con **≥50 %** de líneas de lógica de negocio (casos de uso + reglas de dominio) medido con JaCoCo; se excluyen controladores, configuración y DTO. |
| RNF-18 | Pruebas de API con MockMvc: validaciones, errores, 401/403. |
| RNF-19 | Pruebas de integración con Testcontainers (PostgreSQL + Flyway): (1) capacidad de mesa bajo concurrencia, (2) una papeleta por ciudadano bajo concurrencia, (3) restricción de integridad (unicidad nombre/siglas). |
| RNF-20 | RENAP, correo y almacenamiento sustituibles por dobles de prueba (WireMock opcional). |
| RNF-21 | Logs de texto legibles con SLF4J/Logback. |

## Operación
| ID | Requerimiento |
|---|---|
| RNF-22 | API REST documentada con OpenAPI/Swagger UI. |
| RNF-23 | Dockerfile, Docker Compose, redes, volúmenes, configuración externa reproducible. |
| RNF-24 | Configuración (endpoints y credenciales) externa y distinta por ambiente. |
| RNF-25 | Imagen versionada publicada en Docker Hub y demostración de arranque desde ella. |
| RNF-26 | Timeout configurable para RENAP; no registrar operaciones incompletas. |
| RNF-27 | Zona horaria de negocio: America/Guatemala; persistir instantes en UTC (`timestamptz`). |
