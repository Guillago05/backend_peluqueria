# Requisitos funcionales
## Sistema de gestión de reservas para peluquería

**Versión:** 0.8  
**Estado:** Borrador  
**Última actualización:** 10/12/2026

---

## 1. Introducción

### 1.1. Objetivo

Desarrollar un sistema de gestión de reservas para una peluquería que permita a los clientes solicitar citas de forma rápida y sencilla, sin necesidad de registrarse ni iniciar sesión.

El sistema también proporcionará al peluquero un entorno privado desde el que podrá consultar y gestionar las reservas, los servicios y la disponibilidad del negocio.

### 1.2. Alcance

El proyecto contempla inicialmente el desarrollo de un backend REST independiente de las interfaces de usuario.

En fases posteriores se desarrollarán:

- Una web pública para los clientes.
- Un panel privado para el peluquero.

El backend deberá proporcionar las funcionalidades necesarias para ambas interfaces.

---

## 2. Actores del sistema

### 2.1. Cliente

Usuario que accede a la zona pública para consultar disponibilidad y solicitar una reserva.

No necesita crear una cuenta ni autenticarse.

### 2.2. Peluquero

Usuario autorizado para acceder al panel privado y gestionar las operaciones del negocio.

Debe autenticarse mediante usuario y contraseña.

El sistema estará preparado para admitir varios peluqueros, aunque inicialmente habrá uno.

---

## 3. Requisitos funcionales

### 3.1. Gestión de autenticación y acceso

- **RF-001:** El sistema permitirá al peluquero iniciar sesión mediante usuario y contraseña.
- **RF-002:** El sistema impedirá el acceso a las funcionalidades administrativas a usuarios no autenticados.
- **RF-003:** El sistema permitirá cerrar la sesión del peluquero.
- **RF-004:** La zona pública permitirá consultar información y solicitar reservas sin necesidad de autenticación.
- **RF-005:** La web pública dispondrá de un acceso visible y discreto al inicio de sesión del peluquero.
- **RF-068:** El peluquero podrá cambiar su contraseña indicando la actual.

### 3.2. Consulta de servicios

- **RF-006:** Los clientes podrán consultar el catálogo de servicios disponibles.
- **RF-007:** Cada servicio tendrá, como mínimo, un nombre, una duración y un estado (activo o inactivo). Podrá tener, opcionalmente, un precio; si está informado, se mostrará en la consulta pública del catálogo.
- **RF-008:** El sistema únicamente permitirá seleccionar servicios activos.
- **RF-009:** Los clientes podrán seleccionar uno o varios servicios para una misma reserva.

### 3.3. Consulta de disponibilidad

- **RF-010:** Los clientes podrán consultar los horarios disponibles para solicitar una reserva.
- **RF-011:** La disponibilidad se calculará teniendo en cuenta los horarios de trabajo, la duración de los servicios, las reservas existentes y los bloqueos de disponibilidad.
- **RF-012:** El sistema no ofrecerá horarios que provoquen solapamientos con otras reservas del mismo peluquero.
- **RF-013:** La consulta de disponibilidad tendrá en cuenta las vacaciones, festivos y días de descanso configurados.
- **RF-014:** El cliente podrá consultar disponibilidad y solicitar reservas en cualquier momento, independientemente del horario de apertura del negocio, aunque la cita deberá estar dentro del horario de trabajo configurado.

### 3.4. Creación de reservas

- **RF-015:** Los clientes podrán solicitar una reserva sin registrarse ni iniciar sesión.
- **RF-016:** Para solicitar una reserva, el cliente deberá proporcionar su nombre y teléfono.
- **RF-017:** El cliente podrá seleccionar uno o varios servicios para la reserva.
- **RF-018:** El cliente podrá seleccionar una fecha y hora entre los horarios disponibles.
- **RF-019:** El cliente podrá seleccionar un peluquero concreto o dejar que el sistema le asigne uno automáticamente, cuando existan varios peluqueros.
- **RF-020:** El sistema comprobará nuevamente la disponibilidad antes de confirmar una reserva.
- **RF-021:** Las reservas se confirmarán automáticamente cuando la solicitud sea válida y exista disponibilidad.
- **RF-022:** El sistema impedirá crear reservas que incumplan las reglas de antelación o disponibilidad.
- **RF-023:** El cliente podrá indicar si desea recibir un recordatorio de su cita por WhatsApp.
- **RF-024:** Una reserva confirmada deberá quedar registrada con sus servicios, duración, fecha, hora, cliente y peluquero asignado.

### 3.5. Gestión de reservas por parte del peluquero

- **RF-025:** El peluquero podrá consultar todas las reservas del negocio.
- **RF-026:** El peluquero podrá consultar los detalles de cada reserva.
- **RF-027:** El peluquero podrá modificar la fecha y hora de una reserva.
- **RF-028:** El peluquero podrá cancelar una reserva.
- **RF-029:** El sistema notificará al cliente cuando el peluquero modifique o cancele su reserva.
- **RF-030:** El sistema impedirá modificar una reserva si el nuevo horario provoca un solapamiento.
- **RF-031:** El sistema permitirá consultar las reservas según su fecha y estado.
- **RF-067:** El peluquero podrá crear reservas desde el panel, por ejemplo para clientes que llaman por teléfono o se presentan en el local.

### 3.6. Gestión del catálogo de servicios

- **RF-032:** El peluquero podrá consultar el catálogo completo de servicios.
- **RF-033:** El peluquero podrá crear nuevos servicios.
- **RF-034:** El peluquero podrá modificar la información de los servicios existentes.
- **RF-035:** El peluquero podrá activar o desactivar servicios.
- **RF-036:** Los servicios desactivados no podrán seleccionarse en nuevas reservas.
- **RF-037:** El sistema conservará la información de los servicios asociados a reservas anteriores.

### 3.7. Gestión de horarios y disponibilidad

- **RF-038:** El peluquero podrá configurar los horarios de trabajo de cada día de la semana.
- **RF-039:** El peluquero podrá establecer días de descanso.
- **RF-040:** El peluquero podrá registrar vacaciones y festivos.
- **RF-041:** El peluquero podrá crear bloqueos puntuales de disponibilidad para determinadas fechas y franjas horarias.
- **RF-042:** Antes de aplicar un bloqueo, el sistema identificará las reservas existentes que puedan verse afectadas.
- **RF-043:** El sistema informará al peluquero de las reservas afectadas por un bloqueo.
- **RF-044:** El peluquero deberá gestionar manualmente las reservas afectadas antes de aplicar el bloqueo.
- **RF-045:** El sistema permitirá gestionar horarios de varios peluqueros cuando se incorporen al negocio.
- **RF-066:** Antes de aplicar un cambio de horario semanal, día de descanso, vacaciones o festivo, el sistema identificará las reservas futuras afectadas, las comunicará al peluquero y no aplicará el cambio hasta que las resuelva.

### 3.8. Gestión de cambios en la duración

- **RF-046:** Cuando el peluquero modifique la duración de un servicio, el cambio se aplicará únicamente a las reservas que se creen a partir de ese momento.
- **RF-047:** Las reservas existentes conservarán la duración con la que se crearon, aunque se modifique el servicio.
- **RF-048:** El peluquero podrá ajustar la duración de una reserva concreta. El cambio afectará únicamente a esa reserva y no modificará las reservas posteriores.
- **RF-049:** El sistema impedirá ajustar la duración de una reserva si el cambio provoca un solapamiento con otra reserva o con un bloqueo de disponibilidad.
- **RF-050:** *(Eliminado en la versión 0.2. Sustituido por RF-046 a RF-049.)*

### 3.9. Notificaciones y recordatorios

- **RF-051:** El sistema generará una notificación de confirmación cuando se cree una reserva.
- **RF-052:** El sistema generará una notificación cuando el peluquero modifique una reserva.
- **RF-053:** El sistema generará una notificación cuando el peluquero cancele una reserva.
- **RF-054:** El sistema contemplará el envío de recordatorios una hora antes de la cita.
- **RF-055:** Los recordatorios se enviarán únicamente a los clientes que hayan indicado que desean recibirlos por WhatsApp.
- **RF-056:** En la primera fase, el envío de notificaciones y recordatorios será simulado.
- **RF-057:** El sistema estará preparado para integrar posteriormente un proveedor real de WhatsApp.
- **RF-058:** El cliente podrá confirmar su asistencia a la cita tras recibir el recordatorio.

### 3.10. Disponibilidad: requisitos adicionales

- **RF-059:** El sistema proporcionará los horarios disponibles para una fecha, teniendo en cuenta los servicios seleccionados y las reglas de disponibilidad. Los posibles horarios de inicio se generarán en intervalos de 15 minutos, independientemente de la duración de los servicios seleccionados.
- **RF-060:** El sistema volverá a validar la disponibilidad al recibir una solicitud de reserva, independientemente de los horarios previamente mostrados al cliente.
- **RF-061:** Si el horario solicitado deja de estar disponible antes de confirmar la reserva, el sistema rechazará la operación e informará al cliente para que seleccione otro horario.

### 3.11. Asistencia

- **RF-062:** El sistema registrará la respuesta del cliente y permitirá al peluquero consultar si ha confirmado su asistencia.

### 3.12. Registro de notificaciones

- **RF-063:** El sistema registrará las notificaciones generadas y su estado de procesamiento.
- **RF-064:** El sistema permitirá consultar el historial de notificaciones asociadas a una reserva.
- **RF-065:** El sistema distinguirá entre el procesamiento de una notificación y la respuesta del cliente.

---

## 4. Restricciones de las reservas

Las restricciones que deben cumplir las reservas (antelación mínima y máxima, horario de trabajo, solapamientos, duración, ocupación de disponibilidad y permisos de modificación y cancelación) se definen en [`reglas-de-negocio.md`](reglas-de-negocio.md). Este documento no las repite para evitar contradicciones.

---

## 5. Fuera del alcance inicial

Las siguientes funcionalidades no forman parte de la primera fase:

- Registro y autenticación de clientes.
- Cancelación de reservas por parte de los clientes.
- Modificación de reservas por parte de los clientes.
- Envío real de mensajes mediante WhatsApp Business Platform.
- Aplicación móvil nativa para el peluquero.
- Gestión de pagos online.

Estas funcionalidades podrán valorarse en futuras versiones.

---

## 6. Aspectos pendientes de definición

Los siguientes aspectos deberán concretarse durante el análisis funcional:

- Servicios concretos, precios y duraciones (datos del negocio).
- Datos y permisos específicos de cada peluquero.
- Política de conservación de los datos de clientes y reservas.

---

## 7. Control de versiones

| Versión | Fecha | Descripción |
|---|---|---|
| 0.1 | 10/11/2026 | Primera versión del documento basada en el análisis inicial del proyecto. |
| 0.2 | 24/11/2026 | Antelación máxima fijada en 30 días naturales. Reescritos RF-046 a RF-049 (el cambio de duración de un servicio solo afecta a reservas nuevas; se permite ajustar la duración de una reserva concreta). RF-050 eliminado. |
| 0.3 | 24/11/2026 | La sección 4 se sustituye por una referencia a `reglas-de-negocio.md` para evitar duplicidades. |
| 0.4 | 25/11/2026 | RF-007 admite precio opcional. Se retiran de pendientes los campos adicionales del cliente, la visibilidad de precios, los intervalos de huecos y el tratamiento de servicios desactivados. |
| 0.5 | 25/11/2026 | Añadido RF-066 (conflictos al cambiar horarios, descansos, vacaciones o festivos con reservas existentes). |
| 0.6 | 25/11/2026 | Revisión de coherencia: matiz en RF-014, terminología en RF-058, formato de RF-059 a RF-065 y pendientes actualizados. |
| 0.7 | 10/12/2026 | Añadido RF-067 (el peluquero crea reservas desde el panel). |
| 0.8 | 10/12/2026 | Añadido RF-068 (cambio de contraseña). |