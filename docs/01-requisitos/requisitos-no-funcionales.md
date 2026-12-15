# Requisitos no funcionales
## Sistema de gestión de reservas para peluquería

**Versión:** 0.19
**Estado:** Borrador completo (todas las categorías redactadas y aprobadas por categoría; pendientes de revisión profesional indicados en la sección 9)
**Última actualización:** 10/12/2026

---

## 1. Rendimiento

**RNF-010 Volumen de diseño.** El sistema debe soportar 200 reservas al día en total (margen 10x sobre las 10-20 previstas para un único peluquero), sin cambios de arquitectura.

**RNF-011 Tiempos de respuesta.** Medidos en el backend (percentil 95), en las condiciones de RNF-012:

| Operación | Objetivo p95 |
|---|---|
| Consultar catálogo de servicios | < 200 ms |
| Consultar disponibilidad de una fecha | < 300 ms |
| Crear reserva (incluye revalidación de disponibilidad y control de concurrencia) | < 500 ms |
| Listados y consultas del panel del peluquero | < 500 ms |

**RNF-012 Concurrencia de referencia.** Los objetivos de RNF-011 deben cumplirse con 10 peticiones simultáneas.

**RNF-013 Verificación.** Antes de la primera puesta en producción se realizará una prueba de carga básica que compruebe RNF-010 a RNF-012. Los resultados se documentarán en el plan de pruebas.

**RNF-014 Escalabilidad de diseño.** El backend debe diseñarse para poder escalar horizontalmente (ejecutar varias instancias de la aplicación) sin cambios en su lógica. En la fase 1 no es obligatorio desplegar más de una instancia ni incorporar caché distribuida, balanceo de carga o réplicas de lectura; si el volumen superara RNF-010, esas decisiones se tomarán mediante una ADR.

**RNF-015 Preparación para varios peluqueros.** El modelo de datos y las reglas de disponibilidad deben permitir añadir peluqueros sin rediseñar la base de datos ni la lógica de reservas. Complementa RF-045 y RNF-043.

---

## 2. Disponibilidad y fiabilidad

**RNF-020 Disponibilidad.** El servicio debe estar disponible al menos el 99 % del tiempo en cada mes natural. El cálculo excluye el mantenimiento planificado de RNF-021.

**RNF-021 Mantenimiento planificado.** Las paradas planificadas se realizarán entre las 03:00 y las 05:00 (hora de Madrid), fuera del horario habitual de reservas, y se comunicarán con antelación. Esta ventana es provisional y podrá ajustarse cuando se conozca el horario real del negocio.

**RNF-022 Recuperación de notificaciones.** Tras un reinicio del servidor, las notificaciones pendientes deben procesarse en un máximo de 5 minutos.

**RNF-023 Sin duplicados.** Ninguna notificación se enviará más de una vez, aunque el proceso se interrumpa o reintente. La forma de garantizarlo se decidirá en el diseño, no en este requisito.

**RNF-024 Recordatorios tardíos.** Si un recordatorio no puede enviarse a su hora prevista, se enviará igualmente mientras la cita no haya pasado. Solo se descartará si la cita ya ha tenido lugar o ha sido cancelada.

**RNF-025 Formato de errores.** Los errores de la API seguirán el estándar RFC 7807 (*Problem Details*), con tipo, título, estado HTTP y detalle. No expondrán trazas internas, nombres de clases ni datos sensibles.

---

## 3. Integridad y consistencia

**RNF-030 Sin solapamientos de reservas.** La base de datos debe impedir que dos reservas activas (no canceladas) del mismo peluquero ocupen el mismo intervalo, independientemente de la aplicación. La restricción se aplicará a nivel de PostgreSQL.

**RNF-031 Conflictos de horario.** Si un horario deja de estar disponible antes de confirmar la reserva, la operación se rechaza con un error 409 (RFC 7807) y un mensaje que indique que el horario ya no está disponible, sin crear ninguna reserva parcial (RF-059 a RF-061).

**RNF-032 Atomicidad.** La creación, modificación y cancelación de reservas se ejecutan en una única transacción: la reserva, sus servicios y el evento que originará sus notificaciones se guardan todos o ninguno. Las notificaciones se generan a continuación, de forma asíncrona y con recuperación tras un reinicio (RNF-022, RNF-044).

**RNF-033 Idempotencia en la creación de reservas.** La creación de reservas acepta una cabecera `Idempotency-Key`. Un reintento con la misma clave devuelve la reserva ya creada y no genera una nueva.

**RNF-034 Zona horaria.** Los instantes se almacenan en UTC y se muestran en la zona horaria del negocio (Europe/Madrid). Los intervalos de reserva son semiabiertos `[inicio, fin)`: una cita que termina a las 10:00 no se solapa con otra que empieza a las 10:00.

**RNF-035 Snapshot de servicios.** Cada reserva conserva el nombre y la duración de los servicios aplicados en el momento de reservar, de modo que el historial siga siendo comprensible aunque el catálogo cambie (RF-037). *Pendiente de validar con el cliente final.*

**RNF-036 Bloqueos separados.** Los bloqueos de disponibilidad (RF-041) se almacenan en una tabla distinta de las reservas. Como la restricción de PostgreSQL de RNF-030 solo puede aplicarse dentro de una misma tabla, la ausencia de solapamientos entre bloqueos y reservas se garantiza en la aplicación, bajo un bloqueo asesor de PostgreSQL (`pg_advisory_xact_lock`) con clave derivada del identificador del peluquero, dentro de la misma transacción. Se usa un bloqueo asesor y no el bloqueo de la fila del peluquero, porque esa fila pertenece al módulo `barber` (ver `02-diseno/arquitectura.md`, apartado 4). *Decisión registrada en ADR-0001.*

---

## 4. Mantenibilidad y calidad

**RNF-040 Organización por módulos de dominio.** El código se organiza por funcionalidad de negocio, con los módulos `appointment`, `catalog`, `barber`, `customer`, `notification` y `security`. La configuración técnica (`config`) es un paquete compartido sin lógica de negocio, no un módulo (ver `02-diseno/arquitectura.md`). No se usan carpetas técnicas globales (controllers, services, repositories) que agrupen clases de todos los dominios.

**RNF-041 Límites entre módulos.** Solo el paquete raíz de cada módulo, que contiene su interfaz pública, sus eventos y sus DTO públicos, puede ser usado por otros módulos. Los subpaquetes (`api`, `application`, `domain`, `infrastructure`) son internos. Las dependencias entre módulos son las declaradas explícitamente en cada módulo (`allowedDependencies`), deben ser unidireccionales y no admiten ciclos. Estos límites se verifican automáticamente en las pruebas mediante Spring Modulith.

**RNF-042 Capas internas.** Dentro de cada módulo se separan las responsabilidades en `api` (controladores REST y sus DTO, no accesible desde otros módulos), `application` (casos de uso y transacciones), `domain` (entidades y reglas) e `infrastructure` (persistencia y adaptadores). Las capas internas no son accesibles desde otros módulos.

**RNF-043 Preparación para varios peluqueros.** Los módulos que trabajan con un peluquero (`appointment`, que gestiona reservas, horarios y bloqueos, y `barber`, que guarda su perfil) lo identifican siempre mediante su identificador, de modo que añadir peluqueros no requiera cambiar la estructura de los módulos (complementa RNF-015).

**RNF-044 Comunicación entre módulos mediante eventos.** Un módulo no invoca lógica interna de otro. Cuando un cambio debe notificarse (por ejemplo, una reserva creada o cancelada), se publica un evento que el módulo interesado consume. Spring Modulith permite persistir los eventos en la base de datos, decisión registrada en ADR-0002 para cumplir RNF-022 y RNF-023.

---

## 5. Compatibilidad

**RNF-050 Formato de comunicación.** La API se comunica en JSON codificado en UTF-8, con independencia de los clientes que la consuman (web pública, panel del peluquero o clientes futuros).

**RNF-051 Fechas y horas.** Las fechas y horas se expresan en ISO 8601 con desplazamiento horario (por ejemplo, `2026-11-20T10:00:00+01:00`). Las interfaces las muestran en la hora de Madrid (RNF-034).

**RNF-052 Versionado.** La API se versiona en la ruta (`/api/v1`) desde el primer momento. Solo se crea una nueva versión ante cambios incompatibles con los clientes existentes.

**RNF-053 Cancelación mediante estado.** Las reservas nunca se eliminan físicamente mediante la API. La cancelación se realiza con `PATCH` sobre el estado de la reserva. El servidor valida que la transición de estado sea permitida por las reglas de negocio.

**RNF-054 Códigos HTTP.** Los códigos HTTP se utilizan con el significado siguiente: 200 (éxito), 201 (creación, con cabecera `Location`), 204 (sin contenido), 400 (datos no válidos), 401 (falta autenticación), 403 (sin permiso), 404 (recurso inexistente), 409 (conflicto con el estado actual, por ejemplo horario no disponible, RF-061), 429 (demasiadas peticiones) y 500 (error interno sin detalles). Los errores siguen RNF-025.

**RNF-055 Listados paginados.** Los listados del panel (RF-025, RF-031) son paginados, con un máximo de 100 elementos por página, y permiten filtrar por fecha y estado.

---

## 6. Despliegue y operaciones

**RNF-060 Despliegue.** La aplicación y PostgreSQL se ejecutan en contenedores Docker en una única VPS. La limitación de disponibilidad asociada queda aceptada (ver RNF-020) y registrada en ADR-0003.

**RNF-061 Persistencia de datos.** Los datos de PostgreSQL se almacenan en un volumen independiente del ciclo de vida de los contenedores. Ningún procedimiento rutinario de despliegue puede eliminarlo.

**RNF-062 Copias de seguridad externas.** Se realiza una copia completa de la base de datos al menos una vez al día. Las copias se almacenan fuera de la VPS, en un proveedor distinto, y van cifradas. El proveedor concreto se decidirá antes del primer despliegue en producción y se registrará en una ADR.

**RNF-063 Retención.** Se conservan 7 copias diarias y 4 copias semanales. Los plazos deben alinearse con la política de conservación de datos personales (RNF-084).

**RNF-064 Pruebas de restauración.** Una vez al mes se restaura una copia en un entorno separado y se verifica con una lista de comprobaciones: arranque de la aplicación, acceso del peluquero y última reserva registrada. El resultado se documenta. En una restauración real, además, se repiten las supresiones de datos personales solicitadas desde la fecha de la copia.

**RNF-065 Secretos.** Las contraseñas, claves de cifrado y credenciales del proveedor de copias nunca se incluyen en el repositorio. La clave de cifrado de las copias se guarda separada de estas.

**RNF-066 HTTPS.** Todo el tráfico en producción se sirve por HTTPS, con un proxy inverso que gestiona los certificados.

**RNF-067 Monitorización y registros.** La aplicación expone un endpoint de estado. Se genera una alerta si falla una copia de seguridad, si el disco se llena o si la aplicación deja de responder. Los registros no contienen contraseñas, tokens ni datos personales innecesarios.

**RNF-068 Objetivos de recuperación.** Pérdida máxima de datos (RPO): 24 horas. Tiempo máximo de recuperación del servicio tras un fallo grave (RTO): 4 horas. Este objetivo podrá revisarse más adelante si el negocio lo requiere, lo que implicaría revisar la estrategia de copias.

---

## 7. Seguridad y privacidad

### 7.1. Autenticación y sesiones

**RNF-070 Almacenamiento de contraseñas.** Las contraseñas se almacenan con Argon2 y nunca en texto plano.

**RNF-071 Longitud de contraseña.** La contraseña del peluquero debe tener al menos 12 caracteres. No se exigen cambios periódicos, de acuerdo con la recomendación NIST SP 800-63B.

**RNF-072 Bloqueo por intentos fallidos.** Tras 5 intentos fallidos consecutivos de inicio de sesión desde la misma IP sobre una cuenta, esa combinación de cuenta e IP se bloquea durante 15 minutos. Los intentos desde otras IP no se ven afectados, de modo que un tercero no puede impedir el acceso del peluquero legítimo.

**RNF-073 Caducidad de tokens y rotación.** El access token caduca a los 15 minutos y el refresh token a los 7 días. Cada uso de un refresh token emite uno nuevo y invalida el anterior. Al cerrar sesión, el refresh token queda invalidado.

**RNF-074 Almacenamiento de refresh tokens.** Los refresh tokens se guardan en la base de datos únicamente en forma de hash.

### 7.2. Autorización

**RNF-075 Endpoints privados por defecto.** Todos los endpoints del panel exigen un token válido. Las rutas públicas se listan explícitamente en la configuración; el resto se considera privado.

**RNF-076 Aislamiento de datos.** Un cliente no puede consultar datos de otros clientes ni de otras reservas.

### 7.3. Protección frente a abuso

**RNF-077 Límites de peticiones por IP.** Consulta de disponibilidad: 60 peticiones por minuto. Creación de reservas: 5 peticiones por hora. Inicio de sesión: 10 peticiones por minuto. Confirmación de asistencia: 10 peticiones por minuto.

**RNF-078 Respuesta al exceso.** Al superar un límite, la API responde con 429 (RNF-054).

**RNF-079 Validación en servidor.** Todas las entradas se validan en el servidor (formato de teléfono, longitud de textos y valores permitidos). La validación del frontend no se considera una medida de protección.

### 7.4. Datos personales

**RNF-080 Minimización.** Para reservar solo se solicitan nombre y teléfono (RF-016). Cualquier dato adicional requiere una justificación documentada.

**RNF-081 Consentimiento de WhatsApp.** El consentimiento para recordatorios por WhatsApp es opcional. Se registra la fecha, la hora y la versión del texto informativo aceptado. Quien no consiente no recibe mensajes por WhatsApp; en modificaciones y cancelaciones, el peluquero es avisado para contactarle por otro medio (RN-032).

**RNF-082 Aviso de privacidad.** La web pública muestra un aviso de privacidad antes de enviar una reserva, con la identidad del responsable, la finalidad del tratamiento y la forma de ejercer los derechos. *Texto pendiente de revisión profesional antes de su publicación.*

**RNF-083 Derechos de los interesados.** Los derechos de acceso, rectificación, supresión y oposición se atienden a través del peluquero. El sistema debe permitir localizar y exportar los datos de un cliente para responder a estas solicitudes dentro de plazo.

**RNF-084 Conservación limitada.** Los datos personales se conservan solo durante el tiempo necesario para gestionar la reserva. Después se eliminan o anonimizan, salvo que una obligación legal exija conservarlos más tiempo; en ese caso, se conservan únicamente los datos exigidos y durante el plazo legal. *El plazo concreto queda pendiente de definir con asesoramiento legal.*

**RNF-085 Datos estadísticos.** Los registros estadísticos que no permitan identificar a una persona pueden conservarse.

### 7.5. Aplicación segura

**RNF-086 Dependencias.** Las dependencias se revisan automáticamente con una herramienta de análisis de vulnerabilidades en cada cambio. No se publican versiones con vulnerabilidades críticas conocidas sin justificación documentada.

**RNF-087 Cuenta del peluquero.** La cuenta del peluquero no se crea mediante registro público. Se crea mediante un proceso de configuración controlado.

---

## 8. Pruebas y documentación de la API

**RNF-090 Pruebas de las reglas de negocio.** El dominio y la capa de aplicación de cada módulo deben contar con pruebas automatizadas. No se fija un porcentaje global de cobertura.

**RNF-091 Pruebas de integración con base de datos real.** Las pruebas de integración se ejecutan contra PostgreSQL real (no una base en memoria), aplicando las migraciones de Flyway. Se usa Testcontainers, lo que requiere Docker en el entorno de desarrollo y de integración continua.

**RNF-092 Pruebas de concurrencia.** Existe una prueba que lanza solicitudes simultáneas sobre el mismo hueco y comprueba que solo una tiene éxito y el resto recibe 409 (RNF-030, RNF-031, RNF-036).

**RNF-093 Pruebas de seguridad.** Existen pruebas que verifican el acceso a endpoints privados sin token, el aislamiento entre clientes, los límites de peticiones y el bloqueo por intentos fallidos (RNF-072, RNF-075, RNF-076, RNF-077).

**RNF-094 Integración continua.** Las pruebas se ejecutan automáticamente en cada cambio mediante GitHub Actions. Un cambio con pruebas fallidas no se integra en la rama principal.

**RNF-095 Documentación OpenAPI.** La especificación OpenAPI se genera desde el código con springdoc-openapi y se exporta a `docs/04-api/openapi.yaml` en cada versión publicada. Los cambios incompatibles respecto a la versión anterior se revisan antes de publicar (RNF-052).

**RNF-096 Swagger UI.** La interfaz Swagger UI está desactivada en producción y disponible en desarrollo.

La estrategia detallada de pruebas está en `docs/05-calidad/estrategia-de-testing.md`.

---

## 9. Pendiente

Todas las categorías están redactadas.

Pendientes de revisión profesional o de decisión antes de su aprobación definitiva:

- Plazo concreto de conservación de datos (RNF-084).
- Textos legales del aviso de privacidad y del consentimiento (RNF-082).

Queda para una ADR, antes del primer despliegue en producción, el proveedor de copias (RNF-062).

---

## 10. Control de versiones

| Versión | Fecha | Descripción |
|---|---|---|
| 0.1 | 12/11/2026 | Primera versión con la categoría de Rendimiento aprobada. |
| 0.2 | 13/11/2026 | Añadida la categoría de Disponibilidad y fiabilidad (RNF-020 a RNF-025). |
| 0.3 | 17/11/2026 | Añadida la categoría de Integridad y consistencia (RNF-030 a RNF-036). |
| 0.4 | 19/11/2026 | Añadida la categoría de Mantenibilidad y calidad (RNF-040 a RNF-044). Pendientes: pruebas y OpenAPI. |
| 0.5 | 19/11/2026 | Añadida la categoría de Compatibilidad (RNF-050 a RNF-055). |
| 0.6 | 22/11/2026 | Añadida la categoría de Despliegue y operaciones (RNF-060 a RNF-068). |
| 0.7 | 23/11/2026 | Añadida la categoría de Seguridad y privacidad (RNF-070 a RNF-087). Pendientes: plazo de conservación y textos legales. |
| 0.8 | 24/11/2026 | Añadida la categoría de Pruebas y documentación de la API (RNF-090 a RNF-096). Todas las categorías redactadas. |
| 0.9 | 25/11/2026 | Revisión de coherencia: RNF-030 (reservas no canceladas), RNF-072 (bloqueo por cuenta e IP), RNF-081 (sin consentimiento), referencias y formato corregidos. |
| 0.10 | 25/11/2026 | RNF-040 (seis módulos; `config` es un paquete técnico) y RNF-043 (la agenda vive en `appointment`), alineados con `02-diseno/arquitectura.md`. |
| 0.11 | 25/11/2026 | RNF-041 y RNF-042: la interfaz pública de cada módulo es su paquete raíz; `api` es solo la capa REST y es interna. Resuelve la contradicción entre ambos requisitos. |
| 0.12 | 25/11/2026 | RNF-032: la atomicidad cubre la reserva, sus servicios y el evento; las notificaciones se generan después (ver `02-diseno/arquitectura.md`, apartado 3). |
| 0.13 | 25/11/2026 | RNF-036: el bloqueo del peluquero pasa a ser un bloqueo asesor de PostgreSQL, para no acceder a tablas de otro módulo. |
| 0.14 | 10/12/2026 | RNF-064: tras una restauración real se repiten las supresiones de datos personales. |
| 0.15 | 10/12/2026 | RNF-077: límite para la confirmación de asistencia. |
| 0.16 | 10/12/2026 | RNF-054: el 409 cubre cualquier conflicto con el estado actual. |
| 0.17 | 10/12/2026 | RNF-010: las 200 reservas diarias son en total, no de un solo peluquero. |
| 0.18 | 10/12/2026 | Revisión de coherencia: referencias a las ADR ya redactadas. |
| 0.19 | 10/12/2026 | RNF-051: las horas se muestran en hora de Madrid. |
