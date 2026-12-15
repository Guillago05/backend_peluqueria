# ADR-0001: Prevención de solapamientos de reservas y bloqueos

**Estado:** Aceptada
**Fecha:** 25/11/2026
**Requisitos relacionados:** RF-012, RF-030, RF-049, RF-066; RN-009, RN-010; RNF-030, RNF-031, RNF-036

## Contexto

Un peluquero no puede tener dos reservas activas que se solapen (RN-009), y ninguna reserva puede solaparse con un bloqueo de disponibilidad (RN-010). Varias solicitudes simultáneas pueden competir por el mismo hueco, y el sistema debe aceptar solo una y responder 409 al resto (RNF-031).

La restricción de exclusión de PostgreSQL solo puede aplicarse dentro de una misma tabla. Las reservas y los bloqueos son conceptos distintos y se mantienen en tablas separadas (decisión del 17/11/2026, RNF-036).

## Factores de decisión

- **Imprescindible:** que la base de datos impida los solapamientos entre reservas, aunque falle la aplicación (RNF-030).
- **Imprescindible:** que no se creen solapamientos entre reservas y bloqueos, ni al cambiar horarios (RF-066).
- **Deseable:** que `appointment` no acceda a tablas de otros módulos.
- **Deseable:** no añadir infraestructura (colas, caché, bloqueos distribuidos).

## Alternativas consideradas

### Alternativa 1: solo restricción de exclusión

- **Ventajas:** garantía total en base de datos, sin código de bloqueo.
- **Inconvenientes:** no cubre bloqueos ni cambios de horario, que están en otras tablas.

### Alternativa 2: comprobaciones solo en la aplicación

- **Ventajas:** sin dependencias de PostgreSQL.
- **Inconvenientes:** sin garantía ante concurrencia ni ante un fallo de la aplicación.

### Alternativa 3: reservas y bloqueos en una sola tabla

- **Ventajas:** una única restricción de exclusión lo cubriría todo.
- **Inconvenientes:** mezcla conceptos distintos (una reserva tiene cliente y servicios; un bloqueo no). Descartada al mantener las tablas separadas.

### Alternativa 4: restricción de exclusión más comprobación bajo bloqueo asesor

- **Ventajas:** garantía de base de datos entre reservas y comprobación serializada para bloqueos y horarios. No toca tablas de otros módulos.
- **Inconvenientes:** parte de la garantía vive en la aplicación; requiere pruebas de concurrencia contra PostgreSQL real.

## Decisión

Se adopta la **alternativa 4**:

1. Una restricción de exclusión en la tabla de reservas (`EXCLUDE USING gist` sobre peluquero e intervalo `tstzrange` semiabierto `[inicio, fin)`, con `btree_gist`), que ignora las canceladas (RNF-030).
2. Los bloqueos y horarios en tablas separadas, comprobados en la aplicación dentro de la misma transacción.
3. Un bloqueo asesor de PostgreSQL (`pg_advisory_xact_lock`) con clave derivada del identificador del peluquero, adquirido al crear o modificar reservas, bloqueos u horarios. Se libera al terminar la transacción.

Se usa un bloqueo asesor y no el bloqueo de la fila del peluquero (`SELECT ... FOR UPDATE`), porque esa fila pertenece al módulo `barber` y `appointment` no debe acceder a sus tablas.

## Consecuencias

- **Positivas:**
  - Dos reservas solapadas son imposibles aunque la aplicación falle.
  - No hay infraestructura nueva.
  - La verificación contra bloqueos y horarios está serializada por peluquero.
- **Negativas:**
  - La garantía frente a bloqueos y horarios depende de que todo código que los modifique adquiera el bloqueo.
  - Dos peluqueros con la misma clave de hash se serializan sin necesidad (sin errores).
- **Riesgos y puntos abiertos:**
  - Las pruebas de concurrencia deben ejecutarse contra PostgreSQL real (RNF-092).
  - Con muchos peluqueros habría que revisar el rendimiento del bloqueo por peluquero; con el volumen previsto (RNF-010) no es relevante.
