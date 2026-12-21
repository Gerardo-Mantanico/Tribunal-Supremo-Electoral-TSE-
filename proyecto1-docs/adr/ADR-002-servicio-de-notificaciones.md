# ADR-002 · Selección del servicio de correo

- **Estado:** Propuesto · **Fecha:** 2026-12-15

## Contexto
Se requieren correos a direcciones de prueba, enviados por un **servicio externo al backend** y **verificables en la demo**. No se acepta consola ni simulación en la app. No se requiere contratar servicios.

## Alternativas

| Criterio | **Mailpit** (contenedor SMTP + UI web) | **Mailtrap** (sandbox administrado) | **SendGrid / Amazon SES** |
|---|---|---|---|
| Costo | Gratis | Plan gratuito limitado | Requiere cuenta/verificación de dominio |
| Dependencia de internet en la demo | No | Sí | Sí |
| Verificación visual de mensajes | UI web local + API | UI web | Panel de actividad; correos reales |
| Secretos | Ninguno | Credenciales SMTP/API | API key/SMTP |
| Reproducibilidad (`docker compose up`) | Total | Parcial | Baja |
| Riesgo de enviar correo real por error | Nulo | Nulo | Alto |
| Complejidad de integración | SMTP estándar (`spring-boot-starter-mail`) | SMTP estándar | SDK o SMTP |

## Decisión
**Mailpit** como servicio de correo en contenedor (SMTP en 1025, UI en 8025). Se accede mediante el puerto `MailSender` con un adapter SMTP; cambiar a Mailtrap/SES solo implica configuración (host, puerto, credenciales) o un nuevo adapter.

## Consecuencias
- (+) Demo sin internet, evidencias sencillas, cero secretos, reproducible en Compose.
- (−) No prueba entregabilidad real (SPF/DKIM); aceptable para la simulación.
- Configuración por ambiente: `MAIL_HOST`, `MAIL_PORT`, `MAIL_USER`, `MAIL_PASSWORD`.
