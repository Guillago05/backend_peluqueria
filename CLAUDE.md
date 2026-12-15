# Backend de reservas para peluquería

Backend REST de reservas para una peluquería de barrio. Monolito modular, backend primero. El diseño está cerrado en `docs/`; todavía no hay lógica implementada.

Si `docs/` no está en la raíz del proyecto, avisa antes de seguir.

## Cómo trabajar conmigo

- Responde en **español**, claro y conciso. Actúa como arquitecto y mentor.
- **No he usado Spring con PostgreSQL**: explica cada dependencia, anotación o concepto nuevo la primera vez que aparezca.
- Antes de decidir algo: alternativas, recomendación y **espera mi confirmación**. No des por aprobada una recomendación.
- No cambies por tu cuenta una decisión de `docs/`. Si el código no puede cumplirla, dilo y propón el cambio.
- No repitas preguntas ya resueltas en `docs/`.
- Cuando cambies un documento, di cuál y sube su versión.
- No ejecutes comandos de git salvo que te lo pida.
- No instales ni ejecutes skills sin proponerlas y revisarlas antes.
- No envíes datos privados a servicios externos.

## Documentación

| Para saber | Leer |
|---|---|
| Qué hace el sistema | `docs/01-requisitos/` (`RF`, `RNF`, `RN`, `UC`) |
| Módulos, capas y eventos | `docs/02-diseno/arquitectura.md` |
| Tablas, restricciones y Flyway | `docs/02-diseno/modelo-de-datos.md` |
| Por qué se decidió | `docs/03-decisiones/` |
| Endpoints y errores | `docs/04-api/diseno-api.md` |
| Pruebas | `docs/05-calidad/` |
| Seguridad | `docs/06-seguridad/seguridad.md` |
| Despliegue y copias | `docs/07-operaciones/operaciones.md` |

Lee solo lo que afecte a la tarea.

## Stack

Java 21, Spring Boot, Maven, PostgreSQL 17, Spring Data JPA, Flyway, Spring Security con JWT, Spring Modulith, ArchUnit, springdoc-openapi, JUnit 5, Mockito, Testcontainers y Docker.

## Reglas que no se rompen

- Módulos por funcionalidad: `appointment`, `catalog`, `barber`, `customer`, `notification`, `security`. `config` es un paquete técnico, no un módulo.
- Dependencias permitidas: `appointment` → `catalog`, `barber`, `customer`; `notification` → `appointment`, `customer`. Ninguna otra.
- La interfaz pública de un módulo es su paquete raíz. Sin relaciones JPA entre módulos.
- Capas: `api → application → domain ← infrastructure`. Transacciones solo en `application`.
- Un esquema de PostgreSQL por módulo. El esquema solo lo cambia Flyway (`ddl-auto=validate`); una migración aplicada no se edita.
- Solapamientos: restricción de exclusión más `pg_advisory_xact_lock`.
- Instantes en UTC, mostrados en hora de Madrid. El reloj se inyecta.
- Sin datos personales ni secretos en registros, eventos o repositorio.
- Código, tablas y API en inglés; mensajes de error al usuario en español.
- Las pruebas usan PostgreSQL real, no una base en memoria.

## Comandos

- Compilar y probar: `./mvnw verify` (en PowerShell, `.\mvnw.cmd verify`)
- Arrancar: `./mvnw spring-boot:run`
