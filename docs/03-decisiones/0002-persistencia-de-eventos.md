# ADR-0002: Persistencia de eventos entre módulos con Spring Modulith

**Estado:** Aceptada
**Fecha:** 25/11/2026
**Requisitos relacionados:** RF-051 a RF-053, RF-063; RN-031; RNF-022, RNF-023, RNF-032, RNF-044

## Contexto

Al crear, modificar o cancelar una reserva, el módulo `notification` debe generar notificaciones sin que `appointment` dependa de él (RNF-044). Además:

- La reserva, sus servicios y el aviso de lo ocurrido deben guardarse todos o ninguno (RNF-032).
- Tras un reinicio, las notificaciones pendientes deben procesarse en un máximo de 5 minutos (RNF-022).
- Ninguna notificación puede enviarse más de una vez (RNF-023).

## Factores de decisión

- **Imprescindible:** no perder eventos si el proceso cae después de confirmar la reserva.
- **Imprescindible:** que un fallo en `notification` no impida crear la reserva.
- **Deseable:** no añadir infraestructura (broker de mensajes).
- **Deseable:** aprovechar Spring Modulith, ya elegido para los límites de módulo.

## Alternativas consideradas

### Alternativa 1: listener síncrono dentro de la transacción

- **Ventajas:** atómico por completo; sin concepto de reintento.
- **Inconvenientes:** un fallo de `notification` hace fallar la reserva; sin recuperación tras reinicio.

### Alternativa 2: eventos de Spring asíncronos sin persistencia

- **Ventajas:** simple.
- **Inconvenientes:** el evento se pierde si el proceso cae; no cumple RNF-022.

### Alternativa 3: persistencia de eventos de Spring Modulith

- **Ventajas:** el evento se guarda en la misma transacción que la reserva; se consume después de confirmarla, en otro hilo; los no completados se pueden reenviar al reiniciar. No añade infraestructura.
- **Inconvenientes:** entrega al menos una vez, no exactamente una; la tabla de eventos crece.

### Alternativa 4: tabla de salida propia o broker de mensajes

- **Ventajas:** control total, o desacoplamiento completo con un broker.
- **Inconvenientes:** más código o más infraestructura de la que justifica una sola peluquería.

## Decisión

Se adopta la **alternativa 3**.

- `appointment` publica eventos (`BookingCreated`, `BookingRescheduled`, `BookingCancelled`, `BookingDurationAdjusted`, `BookingClosed`, y desde el 10/12/2026 `CustomerDataExpired`) sin datos personales (RN-031).
- `notification` los consume con `@ApplicationModuleListener`.
- `notification` es idempotente: una clave única por evento y destinatario impide registrar dos veces la misma notificación (RNF-023).
- La atomicidad de RNF-032 cubre la reserva, sus servicios y el evento. Las notificaciones se generan a continuación.

## Consecuencias

- **Positivas:**
  - No se pierden eventos ante un reinicio.
  - Los módulos quedan desacoplados.
  - No hay infraestructura nueva.
- **Negativas:**
  - Entre crear la reserva y registrar la notificación pasa un breve intervalo.
  - La idempotencia debe implementarse y probarse.
- **Riesgos y puntos abiertos:**
  - Limpieza de eventos: resuelta el 10/12/2026, se borran al completarse (apartado 4.2 de `modelo-de-datos.md`).
  - Vigilancia y reintentos: resueltos el 10/12/2026 (`07-operaciones/operaciones.md`, apartado 4).
  - Al implementar, comprobar la configuración exacta de reenvío de eventos pendientes al arrancar, para cumplir los 5 minutos de RNF-022.
