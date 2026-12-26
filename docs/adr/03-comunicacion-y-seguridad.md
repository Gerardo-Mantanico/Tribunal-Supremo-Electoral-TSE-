# ADR-03: Comunicación y seguridad entre servicios

Estado: aceptado · Diciembre de 2026

## Contexto

Los servicios deben encontrarse sin direcciones fijas, y ninguno puede confiar en que la petición pasó por el Gateway. Hay llamadas sin usuario, como la liberación que hace el proceso de recuperación, de modo que propagar el token del ciudadano no siempre es posible.

## Opciones

**Estilo de comunicación**

1. Todo por HTTP: simple, pero encadena la disponibilidad de todos los servicios.
2. Todo por eventos: desacopla, pero los rechazos inmediatos se vuelven asíncronos.
3. HTTP cuando se necesita la respuesta para continuar; eventos para hechos ya ocurridos.

**Credencial entre servicios**

1. Propagar el token del usuario: no sirve sin usuario y daría a los ciudadanos acceso a los endpoints internos.
2. Token emitido por el monolito: centraliza la emisión, pero nadie podría autenticarse con el monolito caído.
3. Token firmado por el servicio que llama, con un secreto distinto al de usuarios.
4. mTLS: más fuerte, pero obliga a administrar certificados.

## Decisión

**Comunicación:** opción 3. Las llamadas HTTP van directas al servicio, con el nombre lógico registrado en Eureka (`http://monolito-electoral/...`). Los hechos de negocio van por RabbitMQ.

| Llama | Llamado | Contrato | Motivo |
|---|---|---|---|
| Empadronamiento | Monolito | `GET /internal/citizens/{cui}` | Validar en RENAP y obtener el correo |
| Empadronamiento | Monolito | `PUT` y `DELETE /internal/seat-reservations/{id}` | Reservar y liberar |
| Votación | Empadronamiento | `GET /internal/elections/{id}/registrations/{cui}` | Respaldo de su copia del padrón |

**Credencial:** opción 3. Cada llamada lleva un JWT con:

- `iss` y `sub`: el servicio que llama;
- `aud`: el servicio de destino; en otro servicio no es válido;
- `role`: `SERVICE`;
- 60 s de vigencia. El receptor rechaza credenciales emitidas para más de 5 minutos.

Se firma con `SERVICE_JWT_SECRET`, distinto de `JWT_SECRET`. Un token firmado con el secreto de usuarios nunca obtiene el rol `SERVICE`, y viceversa.

**Autorización en cada servicio:** `/internal/**` solo admite `SERVICE`; las rutas de usuario exigen `ADMIN`, `REVIEWER` o `CITIZEN`. Sin credencial válida se responde 401; con un rol que no corresponde, 403.

**Gateway:** valida el JWT de usuario en la entrada y enruta solo una lista explícita de rutas, sin `/internal/**`. Es una primera barrera y no sustituye la validación de cada servicio.

## Consecuencias

- Una petición directa a un servicio tiene la misma protección que una que entra por el Gateway.
- Todos los servicios comparten `SERVICE_JWT_SECRET`: quien lo obtenga puede suplantar a cualquiera. Se mitiga con la vigencia corta, el `aud` y su entrega por variable de entorno. Una clave por servicio lo resolvería a costa de más configuración.
- Los relojes de los contenedores deben estar sincronizados.
- El token usa el reloj real aunque el reloj de prueba esté adelantado.
- El tráfico interno no va cifrado; se asume una red privada.
