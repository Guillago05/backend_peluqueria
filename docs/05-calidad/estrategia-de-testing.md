# Estrategia de testing
## Sistema de gestión de reservas para peluquería

**Versión:** 0.4
**Estado:** Borrador
**Última actualización:** 10/12/2026

Complementa los requisitos RNF-090 a RNF-096 de `01-requisitos/requisitos-no-funcionales.md`.

---

## 1. Tipos de pruebas

| Tipo | Qué verifica | Herramientas | Requisitos relacionados |
|---|---|---|---|
| Unitarias | Reglas de negocio: antelación mínima de 2 horas, cálculo de huecos cada 15 minutos, transiciones de estado, duración de la reserva | JUnit 5, Mockito | RF-022, RF-059, RNF-053, RNF-090 |
| Integración | Repositorios, migraciones Flyway y API con PostgreSQL real | JUnit 5, Testcontainers | RNF-030, RNF-032, RNF-091 |
| Concurrencia | Solicitudes simultáneas sobre el mismo hueco: solo una tiene éxito, el resto recibe 409 | JUnit 5 con hilos | RNF-030, RNF-031, RNF-036, RNF-092 |
| Seguridad | Acceso sin token (401), aislamiento entre clientes, límites (429), bloqueo por intentos fallidos | MockMvc o WebTestClient | RNF-072, RNF-075, RNF-076, RNF-077, RNF-093 |
| Arquitectura | Límites entre módulos y ausencia de ciclos; dirección de dependencias entre capas de cada módulo | Spring Modulith, ArchUnit | RNF-041, RNF-042 |
| Módulo | Cada módulo aislado con solo sus dependencias declaradas (eventos entre `appointment` y `notification`, idempotencia, bloqueo asesor) | `@ApplicationModuleTest`, Testcontainers | RNF-022, RNF-023, RNF-036, RNF-044 |
| Rendimiento | Tiempos p95 con 10 peticiones simultáneas | k6 | RNF-011, RNF-012, RNF-013 |
| Restauración | Restaurar una copia y verificar datos | Procedimiento manual documentado | RNF-064 |

## 2. Criterios

- **Cobertura:** no se fija un porcentaje global. Es obligatorio probar el dominio y la capa de aplicación de cada módulo, donde residen las reglas de negocio. No se exige cobertura sobre configuración ni código generado.
- **Base de datos:** las pruebas de integración usan PostgreSQL real mediante Testcontainers. Una base en memoria no reproduce las restricciones de exclusión ni el comportamiento transaccional de PostgreSQL.
- **Concurrencia:** solo una prueba con solicitudes simultáneas puede demostrar que la restricción de RNF-030 funciona. No debe sustituirse por pruebas unitarias.

## 3. Integración continua

- Plataforma: GitHub Actions.
- Las pruebas se ejecutan en cada cambio. Un cambio con pruebas fallidas no se integra en la rama principal.
- El entorno de integración continua debe disponer de Docker para Testcontainers.

## 4. Documentación de la API

- La especificación OpenAPI se genera desde el código con springdoc-openapi.
- Se exporta a `docs/04-api/openapi.yaml` en cada versión publicada.
- Los cambios incompatibles frente a la versión anterior se revisan antes de publicar.
- Swagger UI está desactivada en producción.

## 5. Pruebas de carga

- Herramienta: **k6**, ejecutada con Docker. Los guiones se versionan y fallan si no se cumplen los tiempos de RNF-011.
- Se ejecutan a mano antes de la primera puesta en producción (RNF-013), con datos sintéticos.
- En ese entorno los límites de peticiones (RNF-077) deben poder subirse por configuración.

## 6. Convenciones

- Las pruebas replican los paquetes de cada módulo.
- `*Test` para las unitarias; `*IT` para las que necesitan Docker, que se ejecutan después.
- Nombres en inglés que describen el comportamiento (`rejectsBookingWithLessThanTwoHoursNotice`), con la regla (`RN-001`) en `@DisplayName`.
- Ninguna prueba depende de la hora real: se usa un reloj fijo.

## 7. Casos obligatorios

| Caso | Referencias |
|---|---|
| Disponibilidad y reservas en los días de cambio de hora, en marzo y octubre | RNF-034 |
| Repetir una `Idempotency-Key` con los mismos datos y con datos distintos | RNF-033 |
| Anonimización, incluido el vaciado de los textos de las notificaciones | RNF-084 |
| Reutilización de un refresh token y cambio de contraseña | RNF-073, RF-068 |
| Cambio con `version` desfasada | `diseno-api.md`, apartado 2.4 |
