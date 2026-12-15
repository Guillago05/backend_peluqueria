# Plan de pruebas
## Sistema de gestión de reservas para peluquería

**Versión:** 0.3
**Estado:** Borrador
**Última actualización:** 10/12/2026

Indica qué se prueba, cuándo y con qué resultado. El cómo (tipos, herramientas y convenciones) está en `estrategia-de-testing.md`.

---

## 1. Calendario

| Momento | Pruebas |
|---|---|
| En cada cambio | Unitarias, integración, módulo, arquitectura, concurrencia y seguridad |
| Antes de la primera puesta en producción | Carga y restauración |
| Cada mes | Restauración (RNF-064) |

## 2. Trazabilidad

| Caso de uso o requisito | Qué se prueba | Tipo |
|---|---|---|
| UC-001 Catálogo | Solo servicios activos; precio solo si existe | Integración |
| UC-002 Disponibilidad | Huecos cada 15 minutos, horario, descansos, bloqueos, antelaciones y cambio de hora | Unitaria, integración |
| UC-003 Crear reserva | Alta, revalidación, idempotencia, consentimiento y máximo por teléfono | Unitaria, integración |
| UC-004 Confirmar asistencia | Token válido, caducado e inválido; reserva cancelada; repetición | Integración, seguridad |
| UC-005 Sesión | Entrada, rotación, reutilización, salida y bloqueo | Integración, seguridad |
| UC-006 Consultar reservas | Filtros, paginación, detalle y acceso sin token | Integración, seguridad |
| UC-007 Modificar o cancelar | Transiciones, solapamientos, `version` desfasada, reinicio de la asistencia y avisos (incluido `SKIPPED`) | Unitaria, integración |
| UC-008 Servicios | Alta y cambios; las reservas existentes no se alteran | Integración |
| UC-009 Horarios | Rechazo cuando hay reservas afectadas | Integración, concurrencia |
| UC-010 Bloqueos | Rechazo con reservas afectadas; reserva simultánea | Integración, concurrencia |
| UC-011 Cerrar cita | Solo citas comenzadas y en `CONFIRMED` | Unitaria |
| UC-012 Reserva desde el panel | Sin antelaciones; no en el pasado; consentimiento intacto | Unitaria, integración |
| UC-013 Contraseña | Validación y cierre de sesiones | Integración, seguridad |
| RNF-030, RNF-031 | Solicitudes simultáneas sobre el mismo hueco | Concurrencia |
| RNF-022, RNF-023 | Recuperación tras reinicio y ausencia de duplicados | Módulo |
| RNF-041, RNF-042 | Límites entre módulos y capas | Arquitectura |
| RNF-077 | Límites de peticiones (429) | Seguridad |
| RNF-084 | Anonimización y vaciado de textos | Módulo |

## 3. Escenario de carga

- Datos sintéticos: 30 días a 200 reservas diarias (RNF-010), repartidas entre 10 peluqueros ficticios.
- 10 peticiones simultáneas (RNF-012).
- Se supera si se cumplen los p95 de RNF-011.
- Límites de peticiones subidos en ese entorno.

## 4. Lista de restauración

1. La aplicación arranca con la copia restaurada.
2. El peluquero puede iniciar sesión.
3. Está la última reserva registrada antes de la copia.

En una restauración real se repiten además las supresiones de datos personales solicitadas desde la fecha de la copia.

## 5. Criterios para salir a producción

- Pruebas en verde.
- Carga y restauración superadas.
- Sin vulnerabilidades críticas conocidas, o justificadas (RNF-086).
- Plazo de conservación definido (RNF-084).
- Textos legales revisados (RNF-082).

## 6. Registro de resultados

| Fecha | Prueba | Versión | Resultado | Observaciones |
|---|---|---|---|---|
| | | | | |

---

## Control de versiones

| Versión | Fecha | Descripción |
|---|---|---|
| 0.1 | 10/12/2026 | Calendario, trazabilidad, escenario de carga, restauración y criterios de salida. |
| 0.2 | 10/12/2026 | Reparto de la carga entre 10 peluqueros ficticios. |
| 0.3 | 10/12/2026 | UC-007: asistencia reiniciada y avisos no enviados. |
