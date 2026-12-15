# Arquitectura
## Sistema de gestión de reservas para peluquería

**Versión:** 0.9
**Estado:** Borrador
**Última actualización:** 10/12/2026

Este documento describe cómo se organiza el sistema. Los requisitos se citan por su identificador (`RF-xxx`, `RN-xxx`, `RNF-xxx`) y no se repiten. Las decisiones con alternativas y consecuencias se registran como ADR en `../03-decisiones/`.

## Índice

1. Módulos y responsabilidades
2. Dependencias entre módulos
3. Comunicación entre módulos: llamadas y eventos
4. Capas internas de cada módulo
5. Verificación de límites con Spring Modulith

Decisiones registradas como ADR: [0001 Prevención de solapamientos](../03-decisiones/0001-prevencion-de-solapamientos.md) y [0002 Persistencia de eventos](../03-decisiones/0002-persistencia-de-eventos.md).

---

## 1. Módulos y responsabilidades

### 1.1. Criterio

El sistema es una única aplicación Spring Boot organizada por módulos de dominio (package-by-feature), con separación interna por capas (RNF-040). Los límites entre módulos se verifican con Spring Modulith (RNF-041).

### 1.2. Módulos

| Módulo | Posee (datos y reglas) | Expone | Depende de |
|---|---|---|---|
| `appointment` | Reservas y su estado; duración y copia (snapshot) de los servicios; asistencia y token de confirmación; horarios de trabajo, días de descanso, vacaciones, festivos y bloqueos; cálculo de disponibilidad; control de solapamientos | Consultar disponibilidad; crear, modificar, cancelar y cerrar reservas; confirmar asistencia; emitir enlace de confirmación (para `notification`, ver 3.3); eventos de reserva | `catalog`, `barber`, `customer` |
| `catalog` | Servicios: nombre, duración, precio opcional y estado | Consultar servicios y sus duraciones | Ninguno |
| `barber` | Perfil del peluquero: nombre, estado y enlace a su cuenta | Existencia, nombre y estado del peluquero; crear la ficha inicial (ver 1.3) | Ninguno |
| `customer` | Nombre, teléfono y consentimiento de WhatsApp | Obtener o crear un cliente; consultar sus datos de contacto (para `notification`); localizarlo por teléfono; anonimizar un cliente | Ninguno |
| `notification` | Registro de notificaciones y su estado; programación de recordatorios; canal `SIMULATED`; historial por reserva | Consultar el historial de una reserva | `appointment` (escucha sus eventos y le pide emitir enlaces de confirmación), `customer` (consulta datos de contacto) |
| `security` | Cuentas, contraseñas, tokens de acceso y de refresco; límites de peticiones; bloqueo por intentos fallidos | Autenticación y autorización para el resto; crear la cuenta inicial (ver 1.3) | Ninguno |

`appointment` es el módulo central. Ningún otro módulo depende de él, salvo `notification`. `appointment` nunca depende de `notification`, así que no hay ciclos.

### 1.3. Código técnico compartido

`config` no es un módulo de dominio. Es un paquete técnico sin entidades ni lógica de negocio que contiene el reloj de la aplicación, la configuración de OpenAPI y la de Spring Modulith. No se considera módulo en la verificación de límites.

La **clase de arranque inicial** vive en el paquete raíz de la aplicación, fuera de los módulos. Crea la cuenta del peluquero (`security`) y su ficha (`barber`) a través de sus interfaces públicas, solo si no existe ningún usuario (RNF-087, apartado 4.4 de `modelo-de-datos.md`). Es la única excepción: no contiene reglas de negocio y no añade dependencias entre módulos. Acordado el 10/12/2026.

### 1.4. Decisiones de este apartado

Acordadas el 25/11/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Ubicación de horarios, descansos, vacaciones, festivos y bloqueos | En `appointment` | Son datos de entrada de la disponibilidad. RF-066 y RN-030 exigen comprobar reservas futuras en la misma transacción que el cambio (RNF-036). Si estuvieran en `barber`, habría un ciclo con `appointment`. |
| Módulo `customer` | Módulo propio, con un registro por teléfono normalizado | El consentimiento pertenece al cliente, no a cada reserva, y la anonimización (RNF-084) afecta a un solo lugar. |
| `config` | Paquete técnico, no módulo | Evita que se convierta en un cajón de sastre. |
| Confirmación de asistencia | En `appointment` | Es un atributo de la reserva (RN-021) y el token es de la reserva (RN-028). `notification` solo incluye el enlace en el mensaje. |

### 1.5. Consecuencias y puntos abiertos

- `barber` queda como un módulo pequeño de perfil. Para varios peluqueros (RF-045) no cambia nada: los horarios y bloqueos llevan el identificador del peluquero.
- Un tercero puede reservar con el teléfono de otra persona y cambiar el nombre asociado. El impacto es bajo, porque el cliente no tiene cuenta ni acceso a datos.
- Resueltos en el apartado 3: cómo obtiene `notification` el token de confirmación en claro (3.3) y cómo se genera la notificación de una reserva sin que `appointment` dependa de `notification` (3.2).

---

## 2. Dependencias entre módulos

### 2.1. Dependencias permitidas

| Módulo | Puede usar |
|---|---|
| `appointment` | `catalog`, `barber`, `customer` |
| `notification` | `appointment` (sus eventos y la emisión de enlaces de confirmación), `customer` (datos de contacto) |
| `catalog`, `barber`, `customer`, `security` | Ninguno |

Cualquier otra dependencia está prohibida. No se admiten ciclos (RNF-041).

### 2.2. Reglas

1. **Interfaz pública en el paquete raíz.** Cada módulo expone en su paquete raíz su interfaz de servicio, sus eventos y sus DTO públicos. Los subpaquetes `api` (controladores REST), `application`, `domain` e `infrastructure` son internos (RNF-041, RNF-042).
2. **Intercambio de datos.** Los módulos intercambian identificadores y DTO inmutables (`record`), nunca entidades JPA. No hay relaciones JPA entre módulos, solo columnas con el identificador. Las claves foráneas en base de datos sí se mantienen, porque protegen la integridad sin acoplar el código.
3. **Dependencias declaradas y verificadas.** Cada módulo declara sus dependencias permitidas (`allowedDependencies`) en su `package-info`. Spring Modulith falla en las pruebas si aparece una dependencia no declarada (RNF-041).
4. **`security` aislado.** Ningún módulo depende de `security`. Los endpoints se protegen por rol en la configuración HTTP, que reside en `security`. `barber` guarda solo el identificador de la cuenta. Hoy el peluquero ve todas las reservas del negocio (RF-025), por lo que `appointment` no necesita conocer al usuario autenticado.

### 2.3. Decisiones de este apartado

Acordadas el 25/11/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Ubicación de la interfaz pública | Paquete raíz del módulo (opción A) | Es el comportamiento por defecto de Spring Modulith y no requiere anotaciones adicionales. Resuelve la contradicción entre RNF-041 y RNF-042, que se reformularon. |
| Datos entre módulos | Identificadores y DTO; sin relaciones JPA; claves foráneas sí | Evita acoplamiento de código sin perder integridad. |
| Verificación | `allowedDependencies` por módulo | Convierte la tabla de 2.1 en un control automático. |
| Relación con `security` | Ningún módulo depende de él | Evita que la identidad del usuario se filtre al dominio. |

### 2.4. Consecuencias y puntos abiertos

- Con varios peluqueros (RF-045), `appointment` necesitará saber qué peluquero es el usuario autenticado. Habrá que revisar la regla 4 entonces; la forma natural sería que el controlador (capa `api`) lo resuelva, sin que el dominio dependa de `security`.
- Las claves foráneas entre módulos acoplan el esquema, aunque no el código. Al extraer un módulo a otro servicio habría que sustituirlas por referencias lógicas.

---

## 3. Comunicación entre módulos

### 3.1. Regla general

- **Llamada directa a la interfaz pública** cuando un módulo necesita un dato para decidir. Es síncrona y transaccional. Ejemplo: `appointment` consulta a `catalog`, `barber` y `customer`.
- **Evento** cuando un módulo informa de que algo ocurrió y no espera respuesta. Ejemplo: `appointment` informa a `notification` (RNF-044).

### 3.2. Eventos de reserva

`appointment` publica los siguientes eventos, definidos en su paquete raíz:

| Evento | Se publica cuando |
|---|---|
| `BookingCreated` | Se crea una reserva |
| `BookingRescheduled` | El peluquero cambia la fecha u hora |
| `BookingCancelled` | El peluquero cancela |
| `BookingDurationAdjusted` | El peluquero ajusta la duración |
| `BookingClosed` | La reserva pasa a `COMPLETED` o `NO_SHOW` |
| `CustomerDataExpired` | Se anonimiza un cliente, por plazo o por solicitud (apartado 5 de `modelo-de-datos.md`) |

- Cada evento lleva identificadores y los datos mínimos que `notification` necesita (fecha y hora, indicador de consentimiento). No lleva nombre ni teléfono (RN-031). Cuando `notification` necesita datos de contacto, los pide a `customer`.
- El evento se guarda en la tabla de publicaciones de Spring Modulith dentro de la misma transacción que la reserva y sus servicios. Los tres se guardan o ninguno (RNF-032).
- `notification` lo consume con `@ApplicationModuleListener`: después de confirmar la transacción, en otro hilo. Spring Modulith reintenta los eventos no completados al reiniciar (RNF-022).
- La entrega es al menos una vez. Para evitar duplicados (RNF-023), `notification` es idempotente: una clave única por evento y destinatario impide registrar dos veces la misma notificación.

### 3.3. Enlace de confirmación de asistencia

`notification` no recibe el token en claro por evento ni lo guarda. Cuando programa o envía un recordatorio, llama a una operación pública de `appointment` («emitir enlace de confirmación para la reserva X»). Esa operación genera un token nuevo, guarda solo su hash (RN-028) y devuelve el valor en claro una única vez. Un reintento genera otro token y deja inválido el anterior.

Esto añade una llamada de `notification` a `appointment`, que se refleja en 2.1. No crea ciclos, porque `appointment` no depende de `notification`.

### 3.4. Recordatorios programados

`notification` ejecuta una tarea periódica que busca los recordatorios cuya hora ya llegó y no se han enviado. No se usa un temporizador por recordatorio. Así se recuperan solos tras un reinicio (RNF-022) y los recordatorios tardíos se envían mientras la cita no haya pasado (RNF-024, RN-019).

### 3.5. Decisiones de este apartado

Acordadas el 25/11/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Publicación y consumo de eventos | `@ApplicationModuleListener` con persistencia de eventos de Spring Modulith | El evento no se pierde si el proceso cae, y un fallo de `notification` no impide crear la reserva. El síncrono dentro de la transacción habría acoplado ambos y no tendría reintento. |
| Alcance de la atomicidad | Reserva, servicios y evento; las notificaciones, después | RNF-032 se reformuló para reflejarlo. |
| Eventos publicados | Los de 3.2, sin datos personales | Cumple RN-031 y limita lo que queda guardado en la tabla de eventos. |
| Token de confirmación | Se emite bajo demanda por `appointment` | Evita guardar o transportar el token en claro (RN-028). |
| Recordatorios | Tarea periódica, no temporizadores | Resistente a reinicios y más simple. |

### 3.6. Consecuencias y puntos abiertos

- Entre la creación de la reserva y el registro de la notificación puede pasar un breve intervalo. La confirmación de reserva que ve el cliente es la respuesta 201, no la notificación.
- Si `notification` falla repetidamente con un evento, este queda pendiente en la tabla de publicaciones. La vigilancia y los reintentos están en `07-operaciones/operaciones.md`, apartado 4.
- Los eventos completados se borran de la tabla de publicaciones (apartado 4.2 de `modelo-de-datos.md`).
- **ADR:** [0002 Persistencia de eventos con Spring Modulith](../03-decisiones/0002-persistencia-de-eventos.md) (RNF-044).

---

## 4. Capas internas de cada módulo

### 4.1. Capas y dirección de las dependencias

Cada módulo tiene las cuatro capas de RNF-042. Las dependencias van en un solo sentido:

```
api  →  application  →  domain  ←  infrastructure
```

| Capa | Contiene | No puede |
|---|---|---|
| `api` | Controladores REST y DTO de la API | Contener reglas de negocio ni abrir transacciones |
| `application` | Casos de uso; una transacción por caso de uso | Depender de `api` |
| `domain` | Entidades, reglas, servicios de dominio e interfaces de repositorio | Usar Spring Web ni Spring Security |
| `infrastructure` | Implementación de los repositorios con Spring Data, adaptadores y bloqueos | Ser usada directamente desde `api` |

### 4.2. Reglas

1. **Persistencia.** Las entidades JPA viven en `domain` y pueden llevar anotaciones JPA. Los repositorios se declaran como interfaces en `domain` y se implementan con Spring Data en `infrastructure`.
2. **Transacciones.** Se abren en `application`: un caso de uso, una transacción. Ni los controladores ni `domain` abren transacciones. Las llamadas entre módulos participan en la transacción del llamante.
3. **Objetos de transferencia.** Hay tres clases de objetos, y las entidades nunca salen del módulo:
   - DTO REST, internos a `api`.
   - DTO públicos entre módulos, en el paquete raíz.
   - Entidades, en `domain`.

   El mapeo es manual, con `record` y métodos de conversión. No se usa MapStruct.
4. **Disponibilidad como lógica pura.** El cálculo de huecos es un servicio de dominio sin acceso a datos: `application` le entrega horarios, reservas y bloqueos, y el reloj se inyecta. Así se prueba con pruebas unitarias sin base de datos (RNF-090).
5. **Control de concurrencia.** `appointment` obtiene un bloqueo asesor de PostgreSQL (`pg_advisory_xact_lock`) con clave derivada del identificador del peluquero. Se adquiere en la capa `infrastructure`, a petición de `application`, al crear o modificar una reserva, un bloqueo de disponibilidad o un horario (RNF-036). Se libera al terminar la transacción. Una colisión de clave entre dos peluqueros solo los serializa sin necesidad, no provoca errores. La restricción de exclusión de PostgreSQL sigue protegiendo entre reservas (RNF-030) aunque el bloqueo fallara.

### 4.3. Decisiones de este apartado

Acordadas el 25/11/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Modelo de persistencia | Entidades JPA en `domain`; repositorios como interfaces | Evita duplicar clases y mapeos en un sistema de este tamaño. |
| Transacciones | En `application`, un caso de uso por transacción | Coherente con RNF-042 y RNF-032. |
| DTO y mapeo | Tres clases de objetos; mapeo manual sin MapStruct | Pocos DTO por módulo; una librería añadiría más complejidad que ahorro. |
| Bloqueo del peluquero | Bloqueo asesor de PostgreSQL dentro de `appointment` | La fila del peluquero pertenece a `barber`. RNF-036 se reformuló. |

### 4.4. Consecuencias y puntos abiertos

- Las entidades de `domain` dependen de JPA. Si más adelante se quisiera aislar el dominio, habría que separar las entidades de persistencia.
- El bloqueo asesor es una funcionalidad de PostgreSQL. Las pruebas de concurrencia deben ejecutarse contra PostgreSQL real (RNF-092, `estrategia-de-testing.md`).
- **ADR:** [0001 Prevención de solapamientos](../03-decisiones/0001-prevencion-de-solapamientos.md) (restricción de exclusión más bloqueo asesor, RNF-030 a RNF-036).

---

## 5. Verificación de límites con Spring Modulith

### 5.1. Qué se verifica y cuándo

| Control | Herramienta | Qué detecta | Cuándo |
|---|---|---|---|
| Límites entre módulos | `ApplicationModules.of(...).verify()` (Spring Modulith) | Ciclos, uso de clases internas de otro módulo, dependencias no declaradas en `allowedDependencies` | En cada cambio, en integración continua |
| Capas internas | ArchUnit | Violaciones de la dirección de dependencias del apartado 4 | En cada cambio, en integración continua |
| Aislamiento de un módulo | `@ApplicationModuleTest` con PostgreSQL real (Testcontainers) | Que el módulo funciona con solo sus dependencias declaradas | En cada cambio, en integración continua |

Un fallo en cualquiera de ellos bloquea la integración en la rama principal (RNF-041, `estrategia-de-testing.md`).

### 5.2. Reglas de ArchUnit

- `domain` no depende de `api`, `application` ni `infrastructure`.
- `domain` no usa Spring Web ni Spring Security.
- `api` no accede a `infrastructure`.
- `application` no depende de `api`.

### 5.3. Pruebas de módulo

`@ApplicationModuleTest` se usa sobre todo para el consumo de eventos entre `appointment` y `notification`, la idempotencia de `notification` y el bloqueo asesor. Las reglas de negocio se prueban con pruebas unitarias del dominio (RNF-090).

### 5.4. El paquete `config`

Spring Modulith trata cada paquete de primer nivel como un módulo. Para que `config` no actúe como módulo de dominio, ningún módulo importa clases de `config` y `config` no importa clases de los módulos. El reloj (`Clock`) se inyecta por tipo, sin importar nada de `config`. La verificación del apartado 5.1 lo comprueba.

### 5.5. Documentación generada

Los diagramas de módulos de Spring Modulith (PlantUML) se generan bajo demanda, no en cada compilación, y se copian a `02-diseno/` solo cuando cambia la arquitectura. Así no ensucian el historial de Git ni quedan desactualizados sin aviso.

### 5.6. Decisiones de este apartado

Acordadas el 25/11/2026.

| Decisión | Resolución | Motivo |
|---|---|---|
| Verificación de módulos | Prueba obligatoria que bloquea la integración | Una convención sin control automático acaba rompiéndose. |
| Capas internas | ArchUnit con cuatro reglas | Spring Modulith no comprueba las capas dentro de un módulo. |
| Pruebas por módulo | `@ApplicationModuleTest` con PostgreSQL real | Reproduce el comportamiento transaccional y de bloqueos. |
| Diagramas | Generación bajo demanda | Evita ruido en el control de versiones. |

---

## Control de versiones

| Versión | Fecha | Descripción |
|---|---|---|
| 0.1 | 25/11/2026 | Apartado 1: módulos y responsabilidades. |
| 0.2 | 25/11/2026 | Apartado 2: dependencias entre módulos. |
| 0.3 | 25/11/2026 | Apartado 3: comunicación entre módulos, eventos de reserva y enlace de confirmación. `notification` pasa a depender también de `customer`. |
| 0.4 | 25/11/2026 | Apartado 4: capas internas, transacciones, DTO y bloqueo asesor de PostgreSQL. |
| 0.5 | 25/11/2026 | Apartado 5: verificación de límites (Spring Modulith, ArchUnit, pruebas de módulo). Enlaces a los ADR 0001 y 0002. |
| 0.6 | 27/11/2026 | Tabla 1.2: `appointment` expone la confirmación de asistencia y la emisión del enlace de confirmación; `customer` expone los datos de contacto. Alineado con los apartados 2 y 3. |
| 0.7 | 10/12/2026 | Clase de arranque inicial en el paquete raíz; limpieza de eventos resuelta. |
| 0.8 | 10/12/2026 | Evento `CustomerDataExpired`; `customer` expone la anonimización. |
| 0.9 | 10/12/2026 | Revisión de coherencia: interfaces de `barber` y `customer`. |
