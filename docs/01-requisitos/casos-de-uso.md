# Casos de uso
## Sistema de gestión de reservas para peluquería

**Versión:** 0.7
**Estado:** Borrador
**Última actualización:** 10/12/2026

Este documento describe los flujos principales entre los actores y el sistema. No repite las reglas: las cita mediante sus identificadores (`RF-xxx`, `RN-xxx`, `RNF-xxx`).

## Índice

| ID | Caso de uso | Actor |
|---|---|---|
| UC-001 | Consultar catálogo de servicios | Cliente |
| UC-002 | Consultar disponibilidad | Cliente |
| UC-003 | Crear reserva | Cliente |
| UC-004 | Confirmar asistencia | Cliente |
| UC-005 | Iniciar y cerrar sesión | Peluquero |
| UC-006 | Consultar y filtrar reservas | Peluquero |
| UC-007 | Modificar o cancelar una reserva | Peluquero |
| UC-008 | Gestionar servicios | Peluquero |
| UC-009 | Gestionar horarios y días no laborables | Peluquero |
| UC-010 | Crear un bloqueo de disponibilidad | Peluquero |
| UC-011 | Cerrar una cita | Peluquero |
| UC-012 | Crear una reserva desde el panel | Peluquero |
| UC-013 | Cambiar la contraseña | Peluquero |

---

## Casos de uso del cliente

### UC-001. Consultar catálogo de servicios

- **Actor:** cliente (sin autenticación).
- **Precondiciones:** ninguna.
- **Flujo principal:**
  1. El cliente solicita el catálogo.
  2. El sistema devuelve los servicios activos con nombre, duración y, si está informado, precio.
- **Alternativas:** no hay servicios activos: el sistema devuelve una lista vacía.
- **Referencias:** RF-004, RF-006 a RF-008; RN-027.

### UC-002. Consultar disponibilidad

- **Actor:** cliente.
- **Precondiciones:** el cliente ha elegido uno o varios servicios activos y una fecha.
- **Flujo principal:**
  1. El cliente envía los servicios, la fecha y, opcionalmente, un peluquero.
  2. El sistema calcula la duración total y los huecos de inicio (RN-004), teniendo en cuenta horario de trabajo, reservas activas, bloqueos, vacaciones y festivos.
  3. El sistema descarta los huecos que incumplen la antelación mínima o máxima.
  4. El sistema devuelve la lista de horas de inicio disponibles.
- **Alternativas:**
  - La fecha está fuera de la ventana permitida o algún servicio no está activo: error de validación (400).
  - No hay huecos: el sistema devuelve una lista vacía.
- **Referencias:** RF-009 a RF-014, RF-059; RN-001 a RN-005; RNF-011.

### UC-003. Crear reserva

- **Actor:** cliente.
- **Precondiciones:** el cliente ha consultado la disponibilidad (UC-002).
- **Flujo principal:**
  1. El cliente envía nombre, teléfono, servicios, fecha y hora, peluquero (o «cualquiera»), su preferencia de recordatorio por WhatsApp y una `Idempotency-Key`.
  2. El sistema valida los datos de entrada.
  3. El sistema vuelve a comprobar la disponibilidad y, si se eligió «cualquiera», asigna peluquero.
  4. En una única transacción, el sistema crea la reserva en estado `CONFIRMED`, guarda el nombre y la duración de los servicios, registra el consentimiento de WhatsApp si lo hay y registra el evento de reserva creada.
  5. El sistema responde con 201 y los detalles de la reserva.
  6. De forma asíncrona, a partir del evento, el sistema genera la notificación de confirmación y, si hay consentimiento, programa el recordatorio.
- **Alternativas:**
  - El hueco ya no está disponible: 409 con mensaje claro; el cliente elige otro horario. No se crea nada.
  - Datos no válidos o antelación incumplida: 400.
  - El teléfono ya tiene 3 citas futuras: 409 (RN-035).
  - Se repite la petición con la misma `Idempotency-Key`: el sistema devuelve la reserva ya creada.
  - Se supera el límite de peticiones: 429.
- **Postcondiciones:** la reserva ocupa disponibilidad y la notificación de confirmación queda registrada poco después.
- **Referencias:** RF-015 a RF-024, RF-051, RF-055, RF-059 a RF-061; RN-001 a RN-003, RN-005, RN-011, RN-012, RN-022, RN-026, RN-035; RNF-030 a RNF-033, RNF-035, RNF-077.

### UC-004. Confirmar asistencia

- **Actor:** cliente.
- **Precondiciones:** la reserva está en `CONFIRMED`, la cita no ha pasado y el cliente ha recibido el recordatorio con el enlace de confirmación.
- **Flujo principal:**
  1. El cliente abre el enlace de confirmación incluido en el recordatorio.
  2. El sistema valida el token del enlace y comprueba que la reserva sigue en estado `CONFIRMED` y que la cita no ha pasado.
  3. El sistema registra la asistencia como `CONFIRMED`.
- **Alternativas:**
  - La reserva está cancelada o ya ha pasado: el sistema rechaza la confirmación con un mensaje.
  - La asistencia ya estaba confirmada: no hay cambios.
  - El token no es válido o ha caducado: el sistema rechaza la solicitud con un mensaje genérico que no revela datos de la reserva.
  - Se supera el límite de peticiones: 429.
- **Postcondiciones:** el peluquero puede ver la confirmación; el estado de la reserva no cambia.
- **Notas:** en la primera fase el recordatorio es simulado y su texto, con el enlace, queda registrado en el historial de la reserva (RN-031).
- **Referencias:** RF-058, RF-062, RF-065; RN-021, RN-024, RN-028, RN-031; RNF-075, RNF-076, RNF-077.

---

## Casos de uso del peluquero

### UC-005. Iniciar y cerrar sesión

- **Actor:** peluquero.
- **Precondiciones:** la cuenta existe (creada mediante un proceso controlado).
- **Flujo principal:**
  1. El peluquero envía usuario y contraseña.
  2. El sistema verifica las credenciales.
  3. El sistema emite un access token y un refresh token (RNF-073).
  4. Para cerrar sesión, el peluquero lo solicita y el sistema invalida el refresh token.
- **Alternativas:**
  - Credenciales incorrectas: 401 genérico, sin indicar qué dato falló.
  - Se supera el número de intentos fallidos permitido: bloqueo temporal de esa combinación de cuenta e IP (RNF-072).
  - El access token caduca: el cliente obtiene uno nuevo con el refresh token, que se rota.
  - Refresh token inválido o caducado: 401; hay que volver a iniciar sesión.
  - Se supera el límite de peticiones: 429.
- **Referencias:** RF-001 a RF-003; RNF-070 a RNF-074, RNF-077.

### UC-006. Consultar y filtrar reservas

- **Actor:** peluquero (autenticado).
- **Flujo principal:**
  1. El peluquero solicita el listado, opcionalmente filtrado por fecha y estado.
  2. El sistema devuelve los resultados paginados (RNF-055).
  3. El peluquero abre una reserva y el sistema muestra su detalle: cliente, servicios con la duración aplicada, peluquero, fecha y hora, estado, confirmación de asistencia e historial de notificaciones.
- **Alternativas:**
  - Sin resultados: lista vacía.
  - Sin autenticación válida: 401.
- **Notas:** el panel destaca las citas pasadas que aún no se han cerrado (RN-023).
- **Referencias:** RF-025, RF-026, RF-031, RF-062, RF-064; RN-023; RNF-055.

### UC-007. Modificar o cancelar una reserva

- **Actor:** peluquero (autenticado).
- **Precondiciones:** la reserva está en `CONFIRMED`. Modificar la fecha u hora y cancelar exigen además que la cita no haya comenzado; ajustar la duración se puede hacer también con la cita en curso (RN-033).
- **Flujo principal (modificar fecha u hora):**
  1. El peluquero elige la reserva y la nueva fecha u hora.
  2. El sistema valida que la nueva fecha no esté en el pasado, que cumpla el horario de trabajo y que no haya solapamientos con reservas ni bloqueos. No se aplican las antelaciones mínima y máxima de los clientes.
  3. El sistema guarda el cambio, reinicia la asistencia (RN-036), reprograma los recordatorios y genera la notificación al cliente. Si el cliente no consintió WhatsApp, el sistema indica al peluquero que debe contactarle por otro medio (RN-032).
- **Variante: cancelar.**
  1. El peluquero cambia el estado a `CANCELLED`.
  2. El sistema libera la disponibilidad, cancela los recordatorios pendientes y genera la notificación al cliente.
- **Variante: ajustar duración.**
  1. El peluquero indica la nueva duración de esa reserva.
  2. El sistema valida que no haya solapamiento y guarda el cambio. Las reservas posteriores no se alteran.
- **Alternativas:**
  - Solapamiento o hueco ocupado: 409 y no se guarda ningún cambio.
  - Estado no permitido (reserva ya cancelada o cerrada): 409.
- **Referencias:** RF-027 a RF-030, RF-048, RF-049, RF-052, RF-053; RN-006 a RN-010, RN-015, RN-017, RN-020, RN-029, RN-032, RN-033, RN-036; RNF-030, RNF-031, RNF-053.

### UC-008. Gestionar servicios

- **Actor:** peluquero (autenticado).
- **Flujo principal:**
  1. El peluquero consulta el catálogo completo (activos e inactivos).
  2. Crea un servicio, modifica uno existente o lo activa o desactiva.
  3. El sistema valida y guarda el cambio.
- **Alternativas:**
  - Se modifica la duración: solo afecta a reservas nuevas.
  - Se desactiva un servicio con reservas futuras: las reservas se mantienen sin cambios.
  - Datos no válidos: 400.
- **Referencias:** RF-032 a RF-037, RF-046, RF-047; RN-006, RN-013, RN-025, RN-027.

### UC-009. Gestionar horarios y días no laborables

- **Actor:** peluquero (autenticado).
- **Flujo principal:**
  1. El peluquero define el horario semanal, los días de descanso, las vacaciones y los festivos.
  2. El sistema busca las reservas futuras que quedarían fuera del nuevo horario o dentro de un día no laborable.
  3. Si no hay ninguna, el sistema guarda la configuración y la disponibilidad pública se recalcula.
- **Alternativas:**
  - Hay reservas afectadas: el sistema las lista y no aplica el cambio. El peluquero las resuelve (UC-007) y vuelve a intentarlo.
  - Una reserva se crea entre la comprobación y el guardado: el sistema lo detecta y responde 409.
  - Datos no válidos: 400.
- **Referencias:** RF-038 a RF-040, RF-045, RF-066; RN-003, RN-030; RNF-036.

### UC-010. Crear un bloqueo de disponibilidad

- **Actor:** peluquero (autenticado).
- **Flujo principal:**
  1. El peluquero indica la fecha y el intervalo que quiere bloquear.
  2. El sistema busca las reservas activas que se solapan.
  3. Si no hay ninguna, el sistema crea el bloqueo y deja de ofrecer esos huecos.
- **Alternativas:**
  - Hay reservas afectadas: el sistema las lista y no crea el bloqueo. El peluquero las resuelve (UC-007) y vuelve a intentarlo.
  - Una reserva se crea entre la comprobación y el guardado: el sistema lo detecta y responde 409.
- **Referencias:** RF-041 a RF-044; RN-010, RN-016; RNF-036.

### UC-011. Cerrar una cita

- **Actor:** peluquero (autenticado).
- **Precondiciones:** la reserva está en `CONFIRMED` y la cita ya ha comenzado.
- **Flujo principal:**
  1. El peluquero localiza la cita (UC-006).
  2. La marca como `COMPLETED` o `NO_SHOW`.
  3. El sistema valida la transición y la guarda.
- **Alternativas:** la cita no ha comenzado, o la reserva ya está en un estado final: 409.
- **Referencias:** RN-023; `reglas-de-negocio.md`, sección 3.

### UC-012. Crear una reserva desde el panel

- **Actor:** peluquero (autenticado).
- **Flujo principal:**
  1. El peluquero indica nombre y teléfono del cliente, servicios, fecha y hora.
  2. El sistema valida que la hora no esté en el pasado, que cumpla el horario de trabajo y que no haya solapamientos con reservas ni bloqueos. No se aplican las antelaciones mínima y máxima de los clientes (RN-029).
  3. El sistema crea la reserva en estado `CONFIRMED`, con el mismo registro de servicios y evento que en UC-003. No se modifica el consentimiento de WhatsApp (RN-034).
- **Alternativas:**
  - Hueco ocupado: 409 y no se crea nada.
  - Datos no válidos: 400.
- **Referencias:** RF-067; RN-005, RN-009, RN-010, RN-029, RN-034; RNF-030 a RNF-033, RNF-035.

### UC-013. Cambiar la contraseña

- **Actor:** peluquero (autenticado).
- **Flujo principal:**
  1. El peluquero indica la contraseña actual y la nueva.
  2. El sistema verifica la actual, valida la nueva (RNF-071) y la guarda.
  3. El sistema cierra todas las sesiones y el peluquero vuelve a iniciar sesión.
- **Alternativas:** contraseña actual incorrecta o nueva no válida: 400.
- **Referencias:** RF-068; RNF-070, RNF-071.

---

## Cuestiones abiertas detectadas

Ninguna por ahora.
