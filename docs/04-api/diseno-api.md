# Diseño de la API
## Sistema de gestión de reservas para peluquería

**Versión:** 0.10
**Estado:** Borrador
**Última actualización:** 10/12/2026

Este documento describe la API REST. Los requisitos se citan por su identificador y no se repiten. La especificación OpenAPI se generará desde el código (RNF-095).

## Índice

1. Recursos y endpoints
2. Convenciones
3. Errores
4. Peticiones y respuestas principales
5. Autenticación

---

## 1. Recursos y endpoints

Todas las rutas cuelgan de `/api/v1` (RNF-052).

### 1.1. Públicos

| Método y ruta | Para qué | Módulo |
|---|---|---|
| `GET /services` | Catálogo de servicios activos | `catalog` |
| `GET /barbers` | Peluqueros activos (identificador y nombre) | `barber` |
| `GET /availability?date=&serviceIds=&barberId=` | Huecos libres | `appointment` |
| `POST /bookings` | Crear reserva, con `Idempotency-Key` | `appointment` |
| `POST /attendance-confirmations` | Confirmar asistencia, con el token en el cuerpo | `appointment` |
| `POST /auth/login`, `/auth/refresh`, `/auth/logout` | Sesión | `security` |

Además es público `GET /actuator/health`, fuera de `/api/v1`, para la vigilancia (RNF-067).

### 1.2. Privados

| Método y ruta | Para qué | Módulo |
|---|---|---|
| `GET /admin/bookings`, `GET /admin/bookings/{id}` | Listar con filtros y ver detalle | `appointment` |
| `POST /admin/bookings` | Crear reserva desde el panel, con `Idempotency-Key` (RF-067) | `appointment` |
| `PATCH /admin/bookings/{id}/schedule` | Cambiar fecha u hora | `appointment` |
| `PATCH /admin/bookings/{id}/duration` | Ajustar duración | `appointment` |
| `PATCH /admin/bookings/{id}/status` | Cancelar o cerrar (RNF-053) | `appointment` |
| `GET /admin/bookings/{id}/notifications` | Historial de avisos | `notification` |
| `POST /admin/password` | Cambiar la contraseña (RF-068) | `security` |
| `GET`, `POST /admin/services`; `PUT /admin/services/{id}` | Gestionar servicios, incluido activar o desactivar | `catalog` |
| `GET`, `PUT /admin/barbers/{id}/working-hours` | Horario semanal completo | `appointment` |
| `GET`, `POST /admin/barbers/{id}/time-off`; `DELETE .../time-off/{periodId}` | Vacaciones y festivos | `appointment` |
| `GET`, `POST /admin/barbers/{id}/availability-blocks`; `DELETE .../availability-blocks/{blockId}` | Bloqueos | `appointment` |
| `POST /admin/data-requests/export`, `/admin/data-requests/erasure` | Derechos de los interesados (RNF-083) | `appointment` |

No hay ningún `DELETE` de reservas: eliminar una cita es cancelarla (RN-017, RNF-053).

### 1.3. Decisiones de este apartado

Acordadas el 10/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Rutas privadas | Prefijo `/admin` | Regla de seguridad simple; ninguna respuesta cambia según quién pregunte. |
| Cambios en una reserva | Un `PATCH` para fecha y hora, otro para duración y otro para estado | Cada cambio tiene reglas y eventos propios. |
| Confirmación de asistencia | `POST`, nunca `GET` | La vista previa de enlaces podría confirmar la cita sola. |
| Teléfono en solicitudes de derechos | En el cuerpo, no en la URL | No queda en los registros. |
| Consulta posterior por el cliente | No existe; recibe los datos en el 201 y `Location` apunta a la ruta privada | RNF-076. |

### 1.4. Reservas creadas por el peluquero

`POST /admin/bookings` no admite el consentimiento de WhatsApp (RN-034). No se aplican las antelaciones de los clientes (RN-029).

---

## 2. Convenciones

### 2.1. Formato

- JSON en UTF-8 (RNF-050), con campos en inglés y `camelCase`. Los estados van en mayúsculas (`CONFIRMED`).
- Un campo desconocido en una petición se rechaza con 400.

### 2.2. Fechas y valores

| Dato | Formato |
|---|---|
| Instantes | ISO 8601 con desplazamiento, por ejemplo `2026-12-15T10:00:00+01:00` (RNF-051). Obligatorio al enviar; las respuestas usan el de Madrid |
| Fechas | `2026-12-15` |
| Horas del horario semanal | `09:00` |
| Día de la semana | `MONDAY` a `SUNDAY` |
| Duración | Minutos, entero |
| Precio | Número con dos decimales, en euros |

### 2.3. Paginación

Solo en el listado de reservas (RNF-055).

- Parámetros `page` (desde 0) y `size` (20 por defecto, máximo 100; un valor mayor da 400).
- Filtros `from`, `to` y `status`. Orden por fecha de la cita.
- Respuesta: `content`, `page`, `size`, `totalElements`, `totalPages`.

### 2.4. Cambios simultáneos

- Las respuestas de reservas y servicios incluyen `version`, y sus cambios la envían en el cuerpo. Si está desfasada, 409.
- El horario semanal se reemplaza entero: prevalece el último guardado.

### 2.5. Idempotencia (RNF-033)

- Cabecera `Idempotency-Key` (UUID) obligatoria al crear reservas, en la web y en el panel.
- Misma clave y mismos datos: se devuelve la reserva ya creada.
- Misma clave con datos distintos: 409.
- La clave se conserva 24 horas.

### 2.6. Decisiones de este apartado

Acordadas el 10/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Campos desconocidos | Se rechazan | Un error al escribir un campo no pasa en silencio. |
| Concurrencia en la API | `version` en el cuerpo, en lugar de `ETag` e `If-Match` | Menos trabajo en cliente y servidor. |
| Horario semanal | Sin control de versión | Se reemplaza entero y lo edita un solo peluquero. |
| `Idempotency-Key` | Obligatoria, 24 horas | Evita reservas duplicadas por reintentos. |

---

## 3. Errores

### 3.1. Formato

Los errores usan *Problem Details* (RNF-025), con `application/problem+json`:

```json
{
  "type": "urn:peluqueria:problem:slot-unavailable",
  "title": "Horario no disponible",
  "status": 409,
  "detail": "Ese horario ya no está disponible. Elige otro.",
  "instance": "/api/v1/bookings"
}
```

El cliente decide qué hacer según `type`, que es estable. `title` y `detail` van en español y su redacción puede cambiar.

### 3.2. Catálogo

El `type` completo es `urn:peluqueria:problem:` seguido del sufijo.

| Estado | Sufijo | Cuándo |
|---|---|---|
| 400 | `validation-error` | Datos no válidos; añade `errors`, con `field` y `message` |
| 400 | `booking-window` | Antelación incumplida o fecha en el pasado |
| 401 | `unauthorized` | Sin sesión válida o credenciales incorrectas |
| 403 | `forbidden` | Sin permiso |
| 404 | `not-found` | El recurso no existe |
| 404 | `invalid-confirmation-token` | Enlace no válido o caducado, sin más detalles |
| 409 | `slot-unavailable` | Solapamiento, bloqueo o fuera de horario |
| 409 | `affected-bookings` | Un cambio pisaría citas; añade `affectedBookings` |
| 409 | `invalid-state` | La reserva no admite esa operación |
| 409 | `booking-limit` | El teléfono alcanzó el máximo de citas futuras (RN-035) |
| 409 | `stale-version` | Otro cambio se guardó antes |
| 409 | `idempotency-key-reused` | Misma clave con datos distintos |
| 429 | `too-many-requests` | Límite superado o inicio de sesión bloqueado; con `Retry-After` |
| 500 | `internal-error` | Sin detalles internos |

### 3.3. Decisiones de este apartado

Acordadas el 10/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Identificador del error | `type`, sin campo de código adicional | Es el identificador previsto por el estándar. |
| Idioma de los mensajes | Español | Los leen el cliente y el peluquero. |
| Uso del 409 | Cualquier conflicto con el estado actual | RNF-054 se amplió. |
| Bloqueo por intentos fallidos | 429 con `Retry-After` | Quien se equivoca sabe que debe esperar. |

---

## 4. Peticiones y respuestas principales

El detalle completo de cada esquema estará en la especificación OpenAPI.

### 4.1. Zona pública

**Disponibilidad:** `GET /availability?date=2026-12-15&serviceIds=a&serviceIds=b`

```json
{ "date": "2026-12-15", "durationMinutes": 45,
  "slots": ["2026-12-15T10:00:00+01:00", "2026-12-15T10:15:00+01:00"] }
```

**Crear reserva:** `POST /bookings`

```json
{ "customerName": "Ana", "phone": "600123456",
  "serviceIds": ["a", "b"], "startAt": "2026-12-15T10:00:00+01:00",
  "barberId": null,
  "whatsappConsent": true, "consentTextVersion": "1" }
```

Responde 201 con `id`, `startAt`, `endAt`, `barber` y `services`. No devuelve datos del cliente.

**Confirmar asistencia:** `POST /attendance-confirmations` con `{ "token": "..." }`. Responde 204, también si ya estaba confirmada.

### 4.2. Panel

| Operación | Cuerpo de la petición |
|---|---|
| Crear reserva | Como la pública, sin `whatsappConsent` ni `consentTextVersion` |
| Cambiar fecha u hora | `startAt`, `version` |
| Ajustar duración | `durationMinutes`, `version` |
| Cambiar estado | `status` (`CANCELLED`, `COMPLETED`, `NO_SHOW`), `version` |
| Crear o modificar servicio | `name`, `durationMinutes`, `price`, `active`; `version` al modificar |
| Vacaciones y festivos | `startDate`, `endDate`, `type`, `note` |
| Bloqueo | `startAt`, `endAt`, `reason` |
| Exportar los datos del cliente | `phone` |
| Suprimir los datos del cliente | `phone` o `customerId`, solo uno |

**Detalle de reserva**, que devuelven también los tres cambios:

```json
{ "id": "...", "status": "CONFIRMED", "attendance": "NO_RESPONSE", "version": 2,
  "startAt": "...", "endAt": "...",
  "barber": { "id": "...", "name": "..." },
  "customer": { "id": "...", "name": "Ana", "phone": "+34600123456", "whatsappConsent": false },
  "services": [ { "name": "Corte", "durationMinutes": 30 } ] }
```

**Horario semanal.** Los días que no aparecen son de descanso.

```json
{ "days": [ { "weekday": "MONDAY",
              "intervals": [ { "start": "09:00", "end": "14:00" } ] } ] }
```

### 4.3. Límites de validación (RNF-079)

| Dato | Límite |
|---|---|
| Nombre de cliente o de servicio | Hasta 100 caracteres |
| Notas y motivos | Hasta 200 caracteres |
| Servicios por reserva | De 1 a 10 |
| Duración de un servicio o de una reserva | De 5 a 480 minutos |

### 4.4. Decisiones de este apartado

Acordadas el 10/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Versión del texto de consentimiento | La envía la web y el servidor la valida; obligatoria solo si se acepta | Registra el texto que realmente se mostró (RNF-081). |
| Respuesta de la confirmación | 204, sin datos de la cita | No expone información a quien tenga el enlace (RNF-076). |
| Aviso por otro medio | El panel lo deduce de `whatsappConsent` | Evita un campo redundante (RN-032). |

---

## 5. Autenticación

### 5.1. Funcionamiento

| Paso | Petición | Respuesta |
|---|---|---|
| `POST /auth/login` | `username`, `password` | `accessToken`, `expiresIn` y el refresh token en una cookie |
| `POST /auth/refresh` | Solo la cookie | Access token y cookie nuevos |
| `POST /auth/logout` | Solo la cookie | 204 y se borra la cookie |

El panel envía el access token en `Authorization: Bearer`. Caducidad y rotación: RNF-073. Límites y bloqueo: RNF-072 y RNF-077.

### 5.2. Tokens

- **Refresh token:** cookie `HttpOnly`, `Secure`, `SameSite=Strict`, limitada a `/api/v1/auth`. Panel y API deben estar en el mismo dominio.
- **Access token:** JWT firmado con HS256, con la clave en variables de entorno (RNF-065). Solo lleva el identificador del usuario, el rol y las fechas.
- Cerrar sesión no anula el access token ya emitido, válido hasta 15 minutos.
- Si se reutiliza un refresh token ya rotado, se cierran todas las sesiones del usuario.

### 5.3. Contraseña

- `POST /admin/password`, del módulo `security`, con la contraseña actual y la nueva (RF-068, RNF-071).
- Al cambiarla se cierran todas las sesiones, incluida la actual: hay que volver a entrar.
- Si se olvida, se restablece desde el servidor, sin correo ni SMS (`07-operaciones/operaciones.md`, apartado 5).

### 5.4. Decisiones de este apartado

Acordadas el 10/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Transporte del refresh token | Cookie `HttpOnly` | Un ataque XSS no puede leerlo. |
| Firma del access token | HS256 | La misma aplicación firma y verifica. |
| Anulación del access token | No hay | Evita consultar una lista en cada petición. |
| Reutilización de un refresh token | Cierra todas las sesiones | Puede indicar un robo; dos pestañas renovando a la vez también lo provocarían. |
| Cambio de contraseña | Cierra todas las sesiones | La cookie no llega a `/admin/password` y se mantiene la regla del prefijo. |
| Contraseña olvidada | Restablecimiento en el servidor | Sin proveedor de correo ni SMS. |

---

## Control de versiones

| Versión | Fecha | Descripción |
|---|---|---|
| 0.1 | 10/12/2026 | Apartado 1: recursos y endpoints. |
| 0.2 | 10/12/2026 | Consentimiento en las reservas del panel (RN-034). |
| 0.3 | 10/12/2026 | Apartado 2: convenciones. |
| 0.4 | 10/12/2026 | Apartado 3: errores. |
| 0.5 | 10/12/2026 | Apartado 4: peticiones, respuestas y límites de validación. |
| 0.6 | 10/12/2026 | Apartado 5: autenticación y cambio de contraseña. |
| 0.7 | 10/12/2026 | El cambio de contraseña cierra todas las sesiones. |
| 0.8 | 10/12/2026 | Error `booking-limit`. |
| 0.9 | 10/12/2026 | Revisión de coherencia: endpoint de estado y referencias. |
| 0.10 | 10/12/2026 | La supresión admite el identificador del cliente. |
