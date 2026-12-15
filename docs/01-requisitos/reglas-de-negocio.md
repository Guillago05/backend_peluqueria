# Reglas de negocio
## Sistema de gestión de reservas para peluquería

**Versión:** 0.7
**Estado:** Borrador (estados y reglas adicionales acordados)
**Última actualización:** 10/12/2026

Este documento recoge las reglas que condicionan el comportamiento del sistema, con independencia de la tecnología. Las reglas de la sección 2 proceden de decisiones ya acordadas en `requisitos-funcionales.md`. Las secciones 3 y 4 recogen los estados y reglas acordados el 25/11/2026.

---

## 1. Convenciones

- Los identificadores `RN-xxx` son estables y se pueden citar desde otros documentos.
- Todas las fechas y horas se interpretan en hora de Madrid (RNF-034).
- «Reserva activa» es toda reserva que no está en estado `CANCELLED` (es decir, `CONFIRMED`, `COMPLETED` o `NO_SHOW`). Las reservas activas ocupan disponibilidad (ver sección 3).

---

## 2. Reglas acordadas

### 2.1. Plazos y horarios

| ID | Regla | Referencias |
|---|---|---|
| RN-001 | La reserva debe solicitarse con una antelación mínima de 2 horas respecto al momento de la solicitud. Ejemplo: solicitada a las 15:15, la primera hora posible es las 17:15. | RF-022 |
| RN-002 | La fecha de la cita no puede superar en más de 30 días naturales la fecha de la solicitud. | RF-022 |
| RN-003 | La cita debe estar completamente dentro del horario de trabajo configurado, y no puede caer en vacaciones, festivos ni días de descanso. | RF-011, RF-013 |
| RN-004 | Las horas de inicio ofrecidas se generan en intervalos de 15 minutos, independientemente de la duración de los servicios. | RF-059 |

### 2.2. Duración y ocupación

| ID | Regla | Referencias |
|---|---|---|
| RN-005 | La duración de una reserva es la suma de las duraciones de los servicios seleccionados. | RF-024 |
| RN-006 | Una reserva conserva la duración con la que se creó. Modificar la duración de un servicio solo afecta a las reservas nuevas. | RF-046, RF-047, RNF-035 |
| RN-007 | El ajuste de la duración de una reserva concreta afecta únicamente a esa reserva y no modifica las posteriores. | RF-048 |
| RN-008 | Las reservas activas ocupan disponibilidad. Las canceladas no la ocupan. | RF-012 |
| RN-009 | Un peluquero no puede tener dos reservas activas que se solapen. El intervalo de una reserva es semiabierto `[inicio, fin)`: una cita que termina a las 10:00 y otra que empieza a las 10:00 no se solapan. | RF-012, RF-030, RNF-030, RNF-034 |
| RN-010 | Ninguna reserva ni ajuste de duración puede solaparse con un bloqueo de disponibilidad. | RF-049, RNF-036 |

### 2.3. Creación y gestión

| ID | Regla | Referencias |
|---|---|---|
| RN-011 | Una solicitud válida con disponibilidad se confirma automáticamente. | RF-021 |
| RN-012 | La disponibilidad se vuelve a validar al recibir la solicitud, independientemente de los horarios mostrados antes al cliente. | RF-059 a RF-061 |
| RN-013 | Solo se pueden seleccionar servicios activos en nuevas reservas. | RF-008, RF-036 |
| RN-014 | El cliente no puede modificar ni cancelar su reserva desde el sistema. Debe contactar con el peluquero. | Requisitos funcionales, sección 5 |
| RN-015 | El peluquero puede modificar o cancelar cualquier reserva. | RF-027, RF-028 |
| RN-016 | Los bloqueos de disponibilidad no cancelan reservas automáticamente. Un bloqueo no puede crearse sobre una reserva activa: el peluquero debe resolverla antes. | RF-042 a RF-044 |
| RN-017 | Las reservas nunca se eliminan físicamente; la cancelación es un cambio de estado. | RNF-053 |

### 2.4. Notificaciones y asistencia

| ID | Regla | Referencias |
|---|---|---|
| RN-018 | Los recordatorios por WhatsApp solo se envían a clientes que han indicado que desean recibirlos. | RF-055, RNF-081 |
| RN-019 | El recordatorio se programa una hora antes de la cita. Si no puede enviarse a tiempo, se envía igualmente mientras la cita no haya pasado. | RF-054, RNF-024 |
| RN-020 | Si la reserva se cancela, los recordatorios pendientes se cancelan. Si cambia la cita, se reprograman. | RF-052, RF-053, RNF-023 |
| RN-021 | La confirmación de asistencia es independiente del estado de la reserva y del procesamiento de la notificación. | RF-062, RF-065 |

---

## 3. Estados de la reserva

### 3.1. Estados

| Estado | Significado | Ocupa disponibilidad |
|---|---|---|
| `CONFIRMED` | Reserva creada y válida. Estado inicial. | Sí |
| `CANCELLED` | Cancelada por el peluquero. | No |
| `COMPLETED` | La cita se ha realizado. | Sí |
| `NO_SHOW` | El cliente no se presentó. | Sí |

**Cambio respecto a la propuesta inicial del resumen:** se elimina `PENDING`. Como las reservas válidas se confirman automáticamente (RN-011), ninguna reserva pasa por un estado pendiente, y mantenerlo añadiría un estado que nunca se usa.

### 3.2. Transiciones permitidas

| Desde | Hacia | Quién | Condición |
|---|---|---|---|
| `CONFIRMED` | `CANCELLED` | Peluquero | En cualquier momento antes del inicio de la cita |
| `CONFIRMED` | `COMPLETED` | Peluquero | Una vez iniciada la cita |
| `CONFIRMED` | `NO_SHOW` | Peluquero | Una vez iniciada la cita |
| `CANCELLED`, `COMPLETED`, `NO_SHOW` | — | — | Estados finales; no admiten más transiciones |

Una reserva cancelada no se reactiva: si el cliente quiere volver a la misma hora, se crea una reserva nueva, sujeta a disponibilidad.

### 3.3. Confirmación de asistencia

Se guarda aparte del estado de la reserva (RN-021).

| Valor | Significado |
|---|---|
| `NO_RESPONSE` | El cliente no ha respondido. Valor inicial. |
| `CONFIRMED` | El cliente ha confirmado su asistencia. |

---

## 4. Reglas adicionales

| ID | Regla | Referencias |
|---|---|---|
| RN-022 | Con la opción «cualquiera», se asigna el peluquero disponible con menos reservas activas ese día; en caso de empate, se sigue un orden fijo. Esta regla solo se implementa cuando exista más de un peluquero. | RF-019 |
| RN-023 | El paso de una reserva a `COMPLETED` o `NO_SHOW` lo realiza siempre el peluquero. El panel muestra las citas pasadas que aún no se han cerrado. | Sección 3.2 |
| RN-024 | El cliente solo puede confirmar su asistencia. En la primera fase no se contempla que indique que no asistirá. | RF-058 |
| RN-025 | Al desactivar un servicio, las reservas existentes que lo incluyen se mantienen sin cambios y conservan su información. | RF-036, RF-037, RNF-035 |
| RN-026 | Para reservar solo se solicitan nombre y teléfono. Cualquier dato adicional requiere una justificación documentada. | RF-016, RNF-080 |
| RN-027 | El precio de un servicio es opcional. Si está informado, se muestra en la consulta pública del catálogo; si no, no se muestra. | RF-006, RF-007 |
| RN-028 | El cliente confirma su asistencia mediante un enlace con un token único por reserva. El token es aleatorio e impredecible, se guarda solo en forma de hash, caduca al comenzar la cita y no revela datos personales. Excepción: mientras el canal sea `SIMULATED`, el texto registrado en la notificación incluye el enlace en claro (RN-031). | RF-058, RF-062, RNF-076 |
| RN-029 | Las antelaciones mínima y máxima (RN-001, RN-002) se aplican a las solicitudes de clientes. El peluquero puede crear o modificar una reserva sin esas limitaciones, pero no puede situarla en el pasado y debe respetar el horario laboral, los solapamientos y los bloqueos. | RF-027, RF-030, RF-067 |
| RN-030 | Al cambiar el horario semanal, los días de descanso, las vacaciones o los festivos, el sistema identifica las reservas futuras afectadas y rechaza el cambio hasta que el peluquero las resuelva. Nunca se cancelan automáticamente. | RF-038 a RF-040, RF-044, RF-066 |
| RN-031 | Las notificaciones simuladas se registran con el canal `SIMULATED`, guardan el texto generado y su estado, y se consultan en el historial de la reserva. No se escriben datos personales en los registros. El texto de un recordatorio incluye el enlace de confirmación en claro; con un proveedor real, ese texto dejará de guardarse. | RF-056, RF-063, RF-064, RNF-067 |
| RN-032 | Los avisos de confirmación, modificación, cancelación y ajuste de duración se envían por WhatsApp solo a los clientes que han consentido. Si el cliente no ha consentido, el sistema registra el aviso como `SKIPPED` (no enviado) y el panel indica al peluquero que debe contactarle por otro medio. | RF-029, RF-051 a RF-053, RNF-081 |
| RN-033 | El ajuste de la duración de una reserva puede hacerse mientras esté en `CONFIRMED`, incluso con la cita en curso. Cambiar su fecha u hora, o cancelarla, solo es posible antes de su inicio. | RF-027, RF-028, RF-048 |
| RN-034 | El consentimiento de WhatsApp solo lo da el cliente en el formulario público. Las reservas creadas por el peluquero no lo modifican: un cliente nuevo queda sin consentimiento y uno existente conserva el que tenía. | RF-023, RF-067, RNF-081 |
| RN-035 | Desde la zona pública, un teléfono no puede tener más de 3 citas futuras en estado `CONFIRMED`. El peluquero no tiene este límite. | RF-022, RF-067 |
| RN-036 | Al cambiar la fecha u hora de una reserva, la asistencia vuelve a `NO_RESPONSE` y el enlace de confirmación anterior deja de ser válido. Ajustar la duración no la altera. | RF-027, RF-062 |

---

## 5. Pendiente

- **Plazo de conservación de datos:** pendiente de asesoramiento legal (RNF-084).
- **Avisos de servicio sin consentimiento (RN-032):** confirmar con asesoramiento legal si los avisos de modificación y cancelación pueden enviarse sin consentimiento previo.
