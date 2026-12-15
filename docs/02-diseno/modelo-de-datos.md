# Modelo de datos
## Sistema de gestión de reservas para peluquería

**Versión:** 0.10
**Estado:** Borrador
**Última actualización:** 10/12/2026

Este documento describe cómo se almacenan los datos. Los requisitos se citan por su identificador y no se repiten. Los módulos y sus responsabilidades están en `arquitectura.md`.

## Índice

1. Convenciones generales
2. Tablas por módulo
3. Restricciones e índices
4. Migraciones con Flyway
5. Datos personales, conservación y anonimización

---

## 1. Convenciones generales

### 1.1. Organización por módulos

- Cada módulo tiene su propio esquema de PostgreSQL: `appointment`, `catalog`, `barber`, `customer`, `notification` y `security`. Un módulo solo escribe y consulta tablas de su esquema (apartado 2 de `arquitectura.md`).
- Se permiten claves foráneas entre esquemas: protegen la integridad sin acoplar el código.
- Las migraciones de Flyway forman un único historial, con el módulo en el nombre del archivo, por ejemplo `V003__appointment_crear_reservas.sql`. Un historial por módulo complicaría el orden entre tablas que se referencian.

### 1.2. Identificadores

- Clave primaria `uuid` en todas las tablas, generada por la aplicación.
- Motivo: los identificadores aparecen en la API y los enteros consecutivos permitirían enumerar reservas ajenas. Con el volumen previsto (RNF-010) el coste de índice frente a un entero es irrelevante.

### 1.3. Fechas y horas

| Dato | Tipo | Notas |
|---|---|---|
| Instantes (inicio y fin de una reserva, momentos de creación) | `timestamptz` | Siempre en UTC; se muestran en hora de Madrid (RNF-034). |
| Horario semanal | Día de la semana y `time` | Hora local de Madrid. Un horario de 09:00 a 14:00 debe seguir siéndolo tras el cambio de hora, por lo que no se guarda como instante. |
| Vacaciones y festivos | `date` | Fecha local. |

La aplicación convierte los horarios locales a instantes para cada fecha concreta con la zona horaria de Madrid.

### 1.4. Estados y nombres

- Los estados se guardan como texto con una restricción `CHECK` sobre los valores permitidos. No se usa el tipo `ENUM` de PostgreSQL ni valores numéricos, porque modificar un `ENUM` en una migración es más incómodo.
- Los nombres están en inglés, en `snake_case` y en plural (`bookings`, `booking_services`), coherentes con el código y la API.

### 1.5. Columnas de control

- `created_at` y `updated_at` en todas las tablas.
- Columna `version` (bloqueo optimista de JPA) en las tablas con bloqueo optimista: reservas y servicios. El horario semanal se reemplaza entero y no lo usa (apartado 2.4 de `diseno-api.md`).
- No hay borrado físico de reservas ni de servicios (RN-017, RF-037). Los datos personales se anonimizan sin eliminar filas (RNF-084).

### 1.6. Decisiones de este apartado

Acordadas el 02/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Organización | Un esquema por módulo; historial único de Flyway | Hace visibles los límites del apartado 2 de `arquitectura.md`. |
| Identificadores | `uuid` generado por la aplicación | Evita la enumeración de recursos desde la API. |
| Fechas | `timestamptz` en UTC para instantes; hora local para horarios; `date` para días | Los horarios deben sobrevivir al cambio de hora. |
| Estados y nombres | Texto con `CHECK`; inglés, `snake_case` y plural | Migraciones más sencillas y coherencia con el código. |
| Columnas de control | `created_at`, `updated_at`; `version` en reservas y servicios | Trazabilidad y control de concurrencia optimista. |

### 1.7. Versión

- **Versión de PostgreSQL:** 17 (`07-operaciones/operaciones.md`, apartado 1).

---

## 2. Tablas por módulo

Todas las tablas llevan `id`, `created_at` y `updated_at` según el apartado 1. Aquí solo se indican las columnas propias de cada una. Las restricciones (exclusión, `CHECK`, unicidad) e índices se detallan en el apartado 3.

### 2.1. Resumen

| Esquema | Tabla | Contenido principal |
|---|---|---|
| `security` | `users` | Usuario, hash Argon2, rol, activo |
| `security` | `refresh_tokens` | Hash del token, caducidad, revocación (rotación) |
| `barber` | `barbers` | Nombre, activo, cuenta asociada |
| `catalog` | `services` | Nombre, duración en minutos, precio opcional, activo |
| `customer` | `customers` | Nombre, teléfono normalizado (único), consentimiento y su fecha |
| `appointment` | `bookings` | Peluquero, cliente, inicio y fin, estado, asistencia |
| `appointment` | `booking_services` | Servicio, nombre y duración copiados (RNF-035) |
| `appointment` | `attendance_tokens` | Hash del token y caducidad, uno por reserva |
| `appointment` | `idempotency_keys` | Clave, huella de la petición, reserva resultante (RNF-033) |
| `appointment` | `working_hours` | Peluquero, día de la semana, hora de inicio y de fin |
| `appointment` | `time_off_periods` | Peluquero, rango de fechas, tipo (vacaciones, festivo) |
| `appointment` | `availability_blocks` | Peluquero, inicio y fin, motivo |
| `notification` | `notifications` | Reserva, tipo, canal, estado, hora programada, texto, clave de idempotencia |

### 2.2. Detalle

**`security.users`**: `username` (único, sin distinguir mayúsculas), `password_hash`, `role`, `enabled`.

**`security.refresh_tokens`**: `user_id`, `token_hash` (único), `expires_at`, `revoked_at`. Cada renovación revoca el token usado y crea otro (RNF-073).

**`barber.barbers`**: `name`, `active`, `user_id` (cuenta de `security`).

**`catalog.services`**: `name`, `duration_minutes` (entero mayor que 0), `price` (`numeric(10,2)`, opcional), `active`, `version`.

**`customer.customers`**: `name`, `phone` (normalizado, único), `whatsapp_consent`, `consent_at`, `consent_text_version`, `anonymized_at`. El consentimiento vigente es el de la última reserva; no se guarda historial (ver 2.4).

**`appointment.bookings`**: `barber_id`, `customer_id`, `start_at`, `end_at` (`timestamptz`), `status` (`CONFIRMED`, `CANCELLED`, `COMPLETED`, `NO_SHOW`), `attendance` (`NO_RESPONSE`, `CONFIRMED`), `version`. La duración de la reserva es la diferencia entre `end_at` y `start_at`; el ajuste de duración (RN-007) modifica `end_at`.

**`appointment.booking_services`**: `booking_id`, `service_id`, `service_name` y `duration_minutes` copiados en el momento de reservar (RNF-035). El precio no se copia: RNF-035 no lo exige.

**`appointment.attendance_tokens`**: `booking_id` (único), `token_hash`, `expires_at`. Un único token vigente por reserva; al emitir otro se sustituye el anterior (apartado 3.3 de `arquitectura.md`).

**`appointment.idempotency_keys`**: `idempotency_key` (único), `request_hash`, `booking_id`, `expires_at`.

**`appointment.working_hours`**: `barber_id`, `weekday` (1 a 7), `start_time`, `end_time` (`time`, hora de Madrid). Admite varios tramos por día (turno partido).

**`appointment.time_off_periods`**: `barber_id`, `start_date`, `end_date`, `type` (`VACATION`, `HOLIDAY`), `note`.

**`appointment.availability_blocks`**: `barber_id`, `start_at`, `end_at` (`timestamptz`), `reason`.

**`notification.notifications`**: `booking_id`, `type` (`CONFIRMATION`, `RESCHEDULED`, `CANCELLED`, `DURATION_ADJUSTED`, `REMINDER`), `channel` (`SIMULATED`, `WHATSAPP`), `status` (`PENDING`, `SENT`, `FAILED`, `CANCELLED`, `SKIPPED` si no hay consentimiento; los recordatorios sin consentimiento no se programan), `scheduled_at`, `sent_at`, `content`, `source_event_id` y `attempts`. La pareja `source_event_id` y `type` es única, lo que da la idempotencia de RNF-023 (apartado 3.2 de `arquitectura.md`).

### 2.3. Decisiones de este apartado

Acordadas el 02/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Descansos | Un día de descanso semanal es un día sin filas en `working_hours`; `time_off_periods` solo para fechas concretas | Evita una tabla redundante. |
| Consentimiento de WhatsApp | En `customers`, con fecha; prevalece la última elección; sin historial | Simplicidad; la prueba de consentimiento queda pendiente de asesoramiento legal (RNF-082). |
| Token en el texto de la notificación simulada | Se acepta en claro, como excepción documentada | El token solo permite confirmar asistencia, caduca al empezar la cita y se invalida al emitir otro. Con un proveedor real, el texto con el enlace dejará de guardarse. RN-028 y RN-031 se actualizaron. |
| Estado de límites e intentos fallidos | En memoria (sin tabla) | Es lo más simple en una sola VPS. |

### 2.4. Consecuencias y puntos abiertos

- El estado en memoria de los límites y del bloqueo (RNF-072, RNF-077) se pierde al reiniciar. Si hubiera varias instancias, habría que moverlo a PostgreSQL o a un almacén compartido.
- Sin historial de consentimientos, no hay prueba de consentimientos anteriores. Pendiente de asesoramiento legal (RNF-082).
- Spring Modulith crea su propia tabla de publicación de eventos (ADR 0002). Su esquema y su limpieza están en el apartado 4.

---

## 3. Restricciones e índices

### 3.1. Prevención de solapamientos entre reservas

Es la garantía de RNF-030 (ADR 0001):

```sql
ALTER TABLE appointment.bookings
  ADD CONSTRAINT bookings_no_overlap
  EXCLUDE USING gist (
    barber_id WITH =,
    tstzrange(start_at, end_at, '[)') WITH &&
  )
  WHERE (status <> 'CANCELLED');
```

- El intervalo es semiabierto (RN-009): una cita que termina a las 10:00 no se solapa con otra que empieza a las 10:00.
- El rango se construye con una expresión; no hay columna de rango adicional.
- Las reservas canceladas no cuentan (RN-008).
- Requiere la extensión `btree_gist`.
- Al violarse, PostgreSQL devuelve el error `23P01` (`exclusion_violation`), que la aplicación traduce a 409 (RNF-031).

### 3.2. Restricciones por tabla

| Tabla | Restricción |
|---|---|
| `bookings` | La de 3.1; `end_at > start_at`; `CHECK` de `status` y `attendance` |
| `services` | `duration_minutes > 0`; `price >= 0` si está informado |
| `customers` | `phone` único, con `CHECK` de formato E.164; nombre y teléfono obligatorios salvo anonimizado (5.3) |
| `working_hours` | `weekday` entre 1 y 7; `end_time > start_time` |
| `time_off_periods` | `end_date >= start_date`; `CHECK` de `type` |
| `availability_blocks` | `end_at > start_at` |
| `attendance_tokens` | `booking_id` único; `token_hash` único |
| `idempotency_keys` | `idempotency_key` único |
| `notifications` | `(source_event_id, type)` único; un único recordatorio pendiente por reserva (índice único parcial); `CHECK` de `type`, `channel` y `status` |

Todas las claves foráneas usan `ON DELETE RESTRICT`.

### 3.3. Índices

PostgreSQL no indexa por sí mismo las columnas de clave foránea.

| Tabla | Índice | Uso |
|---|---|---|
| `bookings` | El de la restricción de 3.1 | Solapamientos y huecos de un peluquero |
| `bookings` | `(start_at)`; `(customer_id)` | Listados por fecha; clave foránea |
| `booking_services` | `(booking_id)` | Detalle de la reserva |
| `notifications` | `(booking_id)`; `(scheduled_at)` parcial con `status = 'PENDING'` | Historial; tarea periódica de recordatorios |
| `refresh_tokens` | `(user_id)` | Cierre de sesión |
| `working_hours`, `time_off_periods`, `availability_blocks` | Por peluquero y día o fecha | Cálculo de disponibilidad |

### 3.4. Decisiones de este apartado

Acordadas el 10/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Rango de la restricción de exclusión | Expresión sobre `start_at` y `end_at` | Sin dato duplicado; `tstzrange` es incómodo de mapear en JPA. |
| Formato del teléfono | Normalizado a E.164 en la aplicación (región por defecto: España), con `CHECK` en base de datos | La base actúa como red de seguridad. |
| Solapamientos entre horarios, descansos y bloqueos | Validados en la aplicación | Son inofensivos para la integridad; no pisar reservas ya lo cubre RNF-036. |
| Claves foráneas | `ON DELETE RESTRICT` | No hay borrado físico de reservas ni servicios (RN-017, RF-037). |
| Índices | Solo los que responden a consultas reales y claves foráneas | Volumen bajo (RNF-010); se revisan con datos reales. |

### 3.5. Puntos abiertos

- La librería de normalización de teléfonos se elige en la implementación.

---

## 4. Migraciones con Flyway

### 4.1. Cuentas de base de datos

| Cuenta | Uso | Permisos |
|---|---|---|
| Migración | Flyway | Dueña de los esquemas; crea y modifica objetos, y la extensión `btree_gist` |
| Ejecución | La aplicación en funcionamiento | Solo lee y modifica datos |

`btree_gist` es una extensión de confianza desde PostgreSQL 13: basta el permiso `CREATE` sobre la base de datos, sin superusuario. Las dos cuentas se crean con un script inicial, previo a la primera migración.

### 4.2. Tabla de eventos de Spring Modulith

- La crea Flyway, no la inicialización automática de Modulith.
- Vive en un esquema técnico propio, `events`, porque no pertenece a ningún módulo.
- Cada evento se borra al completarse. El historial útil está en `notification.notifications`.

### 4.3. Reglas de las migraciones

- Una migración aplicada no se edita; las correcciones van en una nueva.
- No hay migraciones de deshacer: se corrige hacia delante o se restaura una copia.
- Cada migración debe seguir funcionando con la versión anterior de la aplicación, para poder volver atrás.
- Flyway se ejecuta al arrancar la aplicación.
- Hibernate solo valida el esquema (`ddl-auto=validate`).
- Las pruebas de integración aplican las mismas migraciones (RNF-091).

### 4.4. Datos iniciales

- Las migraciones no contienen datos reales ni contraseñas.
- La cuenta del peluquero (RNF-087) y su ficha en `barber.barbers` se crean al arrancar, a partir de variables de entorno, solo si no existe ningún usuario. Lo hace una clase de arranque en el paquete raíz (apartado 1.3 de `arquitectura.md`).
- Los datos de ejemplo están en una carpeta aparte, que solo se carga en desarrollo.

### 4.5. Decisiones de este apartado

Acordadas el 10/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Cuentas | Separadas para migración y ejecución | Un fallo en la aplicación no permite alterar el esquema. |
| Tabla de eventos | Creada por Flyway en el esquema `events` | La cuenta de ejecución no necesita permisos de creación. |
| Eventos completados | Se borran al completarse | No se acumulan ni requieren una tarea de purga. |
| Evolución del esquema | Solo hacia delante | Historial reproducible. |
| Datos iniciales | Fuera de las migraciones | Evita credenciales y datos reales en Git. |

### 4.6. Puntos abiertos

- Comprobar al implementar la configuración de Spring Modulith para el esquema y el borrado de eventos, que depende de la versión.

---

## 5. Datos personales, conservación y anonimización

### 5.1. Dónde hay datos de clientes

| Dato | Tratamiento |
|---|---|
| `customers`: nombre y teléfono | Se anonimizan |
| `notifications.content` | Se vacía al anonimizar |
| `idempotency_keys`, `attendance_tokens` | Se borran al caducar, con una tarea de `appointment` |
| Reservas y sus servicios | Se conservan para estadísticas (RNF-085) |

### 5.2. Cuándo se anonimiza

Una tarea diaria anonimiza a los clientes sin citas futuras cuya última cita sea anterior al plazo configurado. El plazo no tiene valor por defecto: la tarea está desactivada hasta configurarlo. Fijarlo es requisito antes de usar el sistema con clientes reales (RNF-084).

### 5.3. Cómo se anonimiza

- Se conserva la fila de `customers`, con `name` y `phone` a `NULL`, sin consentimiento y con `anonymized_at` informado.
- La unicidad y el `CHECK` de formato del teléfono admiten `NULL`. Un `CHECK` exige nombre y teléfono mientras `anonymized_at` sea `NULL`.
- Si el cliente vuelve a reservar, se crea un registro nuevo.

### 5.4. Coordinación entre módulos

`appointment` ejecuta la tarea, porque conoce la fecha de la última cita. En una misma transacción pide a `customer` que anonimice y publica `CustomerDataExpired`. `notification` consume el evento y vacía los textos de las notificaciones de esas reservas. No se añaden dependencias.

### 5.5. Derechos de los interesados (RNF-083)

- **Acceso:** exportación, localizando por teléfono, de los datos del cliente y sus reservas.
- **Supresión:** la misma anonimización, de inmediato. Si hay citas futuras, deben cancelarse antes.

### 5.6. Copias de seguridad

Los datos anonimizados permanecen en las copias hasta que rotan (RNF-063). Tras restaurar una copia, se repiten las supresiones solicitadas desde su fecha (RNF-064; `07-operaciones/operaciones.md`, apartado 3).

### 5.7. Decisiones de este apartado

Acordadas el 10/12/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Plazo de conservación | Configurable, sin valor por defecto | Depende de asesoramiento legal. |
| Forma de anonimizar | Datos personales a `NULL`, conservando la fila | Mantiene la integridad y las estadísticas. |
| Coordinación | Tarea en `appointment` y evento `CustomerDataExpired` | No crea dependencias nuevas. |
| Versión del texto de consentimiento | Columna `consent_text_version` | La exige RNF-081. |

### 5.8. Puntos abiertos

- Plazo de conservación (RNF-084).
- Confirmar con asesoramiento legal que conservar las reservas agrupadas por un identificador sin nombre ni teléfono basta como anonimización.

---

## Control de versiones

| Versión | Fecha | Descripción |
|---|---|---|
| 0.1 | 02/12/2026 | Apartado 1: convenciones generales. |
| 0.2 | 02/12/2026 | Apartado 2: tablas por módulo. |
| 0.3 | 10/12/2026 | Apartado 3: restricciones e índices. |
| 0.4 | 10/12/2026 | Apartado 4: migraciones con Flyway; `version` en `working_hours`. |
| 0.5 | 10/12/2026 | Resuelta la ubicación de la creación de la cuenta inicial. |
| 0.6 | 10/12/2026 | Apartado 5: datos personales, conservación y anonimización; columna `consent_text_version`. |
| 0.7 | 10/12/2026 | Se retira `version` de `working_hours`. |
| 0.8 | 10/12/2026 | PostgreSQL 17, migraciones compatibles con la versión anterior y supresiones tras restaurar. |
| 0.9 | 10/12/2026 | Revisión de coherencia: puntos ya resueltos. |
| 0.10 | 10/12/2026 | Estado `SKIPPED` en las notificaciones. |
