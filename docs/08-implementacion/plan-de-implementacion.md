# Plan de implementación
## Sistema de gestión de reservas para peluquería

**Versión:** 0.3
**Estado:** Aprobado
**Última actualización:** 15/12/2026

## Contexto

El diseño está cerrado en `docs/` y el proyecto de partida es el esqueleto de Spring Initializr (clase de arranque, un test y 5 dependencias). Este plan ordena la implementación en fases pequeñas. Cada fase se empieza cuando se pida.

Las normas de trabajo están en `CLAUDE.md` (raíz). Hay una copia idéntica de `docs/` y de `CLAUDE.md` en `Proyectos SpringBoot\docs`: conviene quedarse solo con la del proyecto para que no diverjan.

---

## 1. Decisiones aprobadas

Aprobadas el 10/12/2026: en todas se adopta la columna «Recomiendo».

### 1.1. Proyecto y herramientas

| # | Decisión | Alternativas | Recomiendo y por qué |
|---|---|---|---|
| D1 | **Repositorio Git.** Hoy el repositorio es tu carpeta de usuario (`C:\Users\guill\.git`) e incluye como candidatos tu certificado `.pfx`, `.claude.json`, etc. Un `git add -A` los subiría. | a) Repositorio propio en la carpeta del proyecto; b) seguir así | **a**. Imprescindible para GitHub Actions (RNF-094). Los comandos de git los ejecutas tú. Revisa aparte si ese repositorio de usuario tiene remoto. |
| D2 | **Ubicación.** El proyecto está en OneDrive | a) Moverlo a `C:\dev\backend_peluqueria`; b) dejarlo | **a**. OneDrive bloquea archivos de `target/` y sincroniza `.env`. |
| D3 | **Paquete base** (hoy `com.guille.peluqueria_app.backend_peluqueria`) | a) `com.guille.peluqueria`; b) el actual | **a**. Java desaconseja los guiones bajos y el nombre repite. `groupId` `com.guille`, `artifactId` `peluqueria-backend`, clase `PeluqueriaApplication`. |
| D4 | **Versión de Spring Boot** | a) 4.1.3; b) 4.1.2; c) 4.2.0 (19/11/2026) | **a**. Es un parche, y Spring Modulith 2.1.3 se compila contra 4.1.3. Pasar a 4.2 se valora antes de producción. |
| D5 | **Plugin GraalVM** (`native-maven-plugin`) | a) Quitarlo; b) dejarlo | **a**. `docs/` despliega en Docker con JVM; la imagen nativa exige GraalVM 25 y complica todo. |

### 1.2. Técnicas

| # | Decisión | Alternativas | Recomiendo y por qué |
|---|---|---|---|
| D6 | **Registro de eventos** de Modulith | a) `starter-jdbc`; b) `starter-jpa` | **a**. `modelo-de-datos.md` 4.2 pide el esquema `events`. La entidad JPA de Modulith no declara esquema y JDBC tiene `spring.modulith.events.jdbc.schema`. Convive con JPA. |
| D7 | **PostgreSQL en desarrollo** | a) `compose.yaml` y `docker compose up`; b) igual más `spring-boot-docker-compose`; c) instalarlo en Windows | **a**. La opción b inyecta una sola cuenta y rompe la separación migración/ejecución. Y Docker hace falta igualmente para las pruebas. |
| D8 | **Errores comunes.** Los módulos no pueden compartir clases (`config` no se importa) | a) Cada módulo traduce sus errores en su `api`; `config` solo los genéricos; b) módulo `shared` nuevo | **a**. Cumple `docs/` a cambio de algo de repetición. |
| D9 | **Límites de peticiones** | a) Bucket4j + Caffeine en memoria; b) código propio | **a**. Algoritmo probado y claves que caducan solas. |
| D10 | **Teléfonos** (punto abierto 3.5 del modelo) | a) libphonenumber; b) expresión regular | **a**. Normaliza bien a E.164. |

### 1.3. Huecos funcionales (cambian documentos)

| # | Hueco | Recomiendo | Documento a subir de versión |
|---|---|---|---|
| D11 | **Cliente que entra sin cita.** RN-029 prohíbe el pasado: «ahora mismo» ya es pasado al llegar la petición | El peluquero puede usar el cuarto de hora en curso | `reglas-de-negocio.md` |
| D12 | **Rejilla de 15 minutos** (RN-004): no dice desde dónde se cuenta ni si obliga al reservar | Horas :00, :15, :30, :45. Obligatoria en la web, libre en el panel | `reglas-de-negocio.md` |
| D13 | **Ajustar duración fuera de horario.** RN-029 exige horario laboral; RF-049 y UC-007 solo solapamientos | Solo comprobar reservas y bloqueos: una cita puede alargarse tras el cierre | `reglas-de-negocio.md` |
| D14 | **Eventos desordenados.** Un reintento de «creada» tras «cancelada» programaría un recordatorio de una cita cancelada | Al enviar, «emitir enlace» rechaza citas no `CONFIRMED` o pasadas y devuelve la hora vigente | `arquitectura.md` |
| D15 | **Consentimiento retirado** con recordatorio ya programado | Comprobar el consentimiento también al enviar (queda `SKIPPED`) | `reglas-de-negocio.md` |

---

## 2. Qué tienes instalado

| Herramienta | Estado | Para qué sirve | Qué hacer |
|---|---|---|---|
| JDK 21.0.12 (Oracle) | ✅ | Compilar y ejecutar | Definir `JAVA_HOME` (está vacío). Las actualizaciones de Oracle JDK 21 posteriores a septiembre de 2026 cambian de licencia: si actualizas, mejor Eclipse Temurin 21 |
| Maven | No en PATH | Construir | Nada: `mvnw.cmd` descarga la 3.10.1 |
| Git, curl, winget | ✅ | — | Nada |
| WSL 2 | ❌ | Linux ligero sobre el que corre Docker | `wsl --install` como administrador y reiniciar |
| Docker Desktop | ❌ | Ejecutar PostgreSQL, Testcontainers, k6 y la imagen final | `winget install Docker.DockerDesktop` |
| PostgreSQL / `psql` | ❌ | Base de datos | Nada: irá en Docker, con `psql` dentro del contenedor |

El equipo es suficiente (32 GB, 640 GB libres, hipervisor activo, puertos 5432 y 8080 libres).

---

## 3. Dependencias y plugins

Verificado en Maven Central (POM y BOM oficiales). «BOM» = la versión la fija Spring Boot y no se escribe.

### 3.1. Actuales

| Artefacto | Para qué | ¿Se queda? |
|---|---|---|
| `spring-boot-starter-webmvc` | API REST y servidor Tomcat | Sí |
| `spring-boot-starter-security` | Autenticación y autorización | Sí; en la fase 1 con una cadena mínima (todo privado salvo `health`) |
| `spring-boot-devtools` | Reinicio automático al editar | Sí |
| `spring-boot-starter-webmvc-test`, `-security-test` | JUnit, Mockito, MockMvc, usuarios simulados | Sí |
| `spring-boot-maven-plugin` | Arrancar y empaquetar | Sí |
| `native-maven-plugin` | Imagen nativa GraalVM | **Sobra** (D5) |

### 3.2. Nuevas

| Artefacto | Versión | Para qué | Fase |
|---|---|---|---|
| `spring-boot-starter-data-jpa` (+`-test`) | BOM | JPA/Hibernate: objetos Java ↔ tablas | 1 |
| `org.postgresql:postgresql` | BOM 42.7.14 | Driver JDBC | 1 |
| `spring-boot-starter-flyway` (+`-test`) | BOM (Flyway 12.4.0) | Migraciones versionadas del esquema | 1 |
| `org.flywaydb:flyway-database-postgresql` | BOM | Soporte PostgreSQL de Flyway | 1 |
| `spring-boot-starter-actuator` (+`-test`) | BOM | `/actuator/health` | 1 |
| `spring-boot-testcontainers`, `testcontainers-postgresql`, `testcontainers-junit-jupiter` | BOM 2.0.5 | PostgreSQL real y desechable en pruebas | 1 |
| `spring-modulith-bom`, `-starter-core`, `-starter-test` | 2.1.3 | Verificar límites entre módulos | 1 |
| `com.tngtech.archunit:archunit-junit5` | **1.4.2** | Reglas de capas. No la 1.5.1: Modulith 2.1.3 usa 1.4.2 | 1 |
| `maven-failsafe-plugin` | BOM | Ejecutar las pruebas `*IT` en `verify` | 1 |
| `spring-boot-starter-validation` (+`-test`) | BOM | `@NotBlank`, `@Size`… en las peticiones | 2 |
| `springdoc-openapi-starter-webmvc-ui` | 3.2.1 | OpenAPI y Swagger UI. Su web declara compatibilidad con 4.1; alternativa 3.1.1 | 2 |
| `spring-boot-starter-security-oauth2-resource-server` (+`-test`) | BOM | Firmar y validar JWT | 3 |
| `org.bouncycastle:bcprov-jdk18on` | 1.87 | Necesaria para Argon2 | 3 |
| `com.bucket4j:bucket4j_jdk17-core` | 8.23.0 | Límites de peticiones | 3 |
| `com.github.ben-manes.caffeine:caffeine` | BOM 3.2.4 | Caché en memoria para esos límites | 3 |
| `com.googlecode.libphonenumber:libphonenumber` | 9.0.45 | Normalizar teléfonos | 6 |
| `spring-modulith-starter-jdbc` | 2.1.3 | Guardar eventos en la base de datos | 8 |

No se añaden Lombok ni MapStruct. k6, Trivy, Dependabot y Caddy no son dependencias de Maven (fases 1 y 13).

Fuentes: [Maven Central](https://repo.maven.apache.org/maven2/), [springdoc](https://springdoc.org/), [eventos de Modulith](https://docs.spring.io/spring-modulith/reference/events.html), [Flyway y PostgreSQL](https://documentation.red-gate.com/flyway/reference/database-driver-reference/postgresql-database) (verificado hasta PostgreSQL 18).

---

## 4. Entorno local

**Desarrollo**
- `compose.yaml` con `postgres:17`, volumen y comprobación de salud.
- `docker/postgres/init/01-roles.sh` crea `peluqueria_migration` (dueña de la base, la usa Flyway) y `peluqueria_app` (solo datos) (`modelo-de-datos.md` 4.1).
- Contraseñas en `.env` (fuera de Git), con un `.env.example` en el repositorio. Spring lo lee con `spring.config.import=optional:file:.env[.properties]`.
- Perfil `dev`: carga además los datos de ejemplo de `db/devdata` y activa Swagger UI.

**Pruebas**
- Testcontainers arranca su propio `postgres:17`, con el **mismo script de roles** y las mismas migraciones. La aplicación se conecta con las dos cuentas, así un permiso que falte falla en las pruebas.
- No usan la base de desarrollo. Solo necesitan Docker Desktop abierto.

---

## 5. Estructura inicial

```
com.guille.peluqueria
├── PeluqueriaApplication         arranque
├── InitialSetup                  cuenta y ficha iniciales (fase 3)
├── config/                       reloj, OpenAPI, errores genéricos (no es módulo)
├── appointment/  catalog/  barber/  customer/  notification/  security/
│   ├── package-info.java         @ApplicationModule(allowedDependencies = …)
│   ├── (raíz)                    interfaz pública, eventos, DTO
│   ├── api/                      controladores y DTO REST
│   ├── application/              casos de uso y @Transactional
│   ├── domain/                   entidades, reglas, interfaces de repositorio
│   └── infrastructure/           Spring Data, bloqueos, adaptadores
src/main/resources/db/migration/  V001__security_…, V002__barber_…
src/main/resources/db/devdata/    solo perfil dev
```

- `allowedDependencies = {}` prohíbe todo; **omitirlo lo permite todo**, así que se declara en los seis.
- `config` se excluye de la verificación de módulos; las pruebas de módulo aportan su propio `Clock`.
- Los paquetes de capa se crean cuando tengan contenido.

---

## 6. Fases

Regla de cierre de cada fase: `.\mvnw.cmd verify` en verde, la aplicación arranca, repites las comprobaciones de lo nuevo y no se pasa a la siguiente sin tu visto bueno.

### Fase 0. Verificación de la instalación
Antes: instalar WSL y Docker, `JAVA_HOME`, D1 y D2. Sin código.

| Comando (PowerShell) | Resultado esperado |
|---|---|
| `java -version; javac -version` | 21.x en ambos |
| `$env:JAVA_HOME` | Ruta del JDK 21 |
| `wsl --version` | Muestra versión de WSL 2 |
| `docker run --rm hello-world` | «Hello from Docker!» |
| `docker compose version` | v2 o superior |
| `docker run -d --name pgcheck -e POSTGRES_PASSWORD=prueba postgres:17` y después `docker exec pgcheck psql -U postgres -c "select version(); create extension btree_gist;"` | PostgreSQL 17.x y `CREATE EXTENSION` |
| `docker rm -f pgcheck` | Se elimina |
| `.\mvnw.cmd -v` | Maven 3.10.1 con Java 21 |
| `.\mvnw.cmd verify` | `BUILD SUCCESS`, 1 prueba |

**Aprendes:** qué es un contenedor, una imagen y el Maven Wrapper.

### Fase 1. Cimientos
- **Objetivo:** aplicación conectada a PostgreSQL, con límites vigilados e integración continua.
- **Construye:** D3 a D5; dependencias de fase 1; `compose.yaml` y roles; `.gitignore`; Flyway (extensión, seis esquemas más `events`, permisos); `ddl-auto=validate`; módulos vacíos; `Clock`; Problem Details genérico; `health`; GitHub Actions y Dependabot (acciones fijadas por hash).
- **Cubre:** RNF-025, 034, 040-042, 061, 065, 067, 086, 091, 094.
- **Pruebas:** arranque contra Testcontainers; `ApplicationModules.verify()`; las 4 reglas de ArchUnit.
- **Compruebas:**

| Comando | Esperado |
|---|---|
| `docker compose up -d; docker compose ps` | `healthy` |
| `docker compose exec db psql -U peluqueria_app -d peluqueria -c "create table catalog.x(i int)"` | `permission denied` |
| `.\mvnw.cmd spring-boot:run` | Log de Flyway aplicando las migraciones |
| `curl.exe http://localhost:8080/actuator/health` | `{"status":"UP"}` |
| `.\mvnw.cmd verify` | Aparecen pruebas de surefire y de failsafe |
| Importar a propósito una clase de `barber` desde `catalog` y `verify` | **Falla**; se revierte |
| Subir a GitHub | Workflow en verde |

- **Aprendes:** `DataSource` y pool de conexiones, esquemas y roles de PostgreSQL, Flyway, Testcontainers, módulos.

### Fase 2. Catálogo público
- **Objetivo:** primer recorrido completo base de datos → API.
- **Construye:** tabla `catalog.services`, entidad, repositorio, caso de uso, `GET /api/v1/services`, datos de ejemplo, OpenAPI.
- **Cubre:** UC-001; RF-004, 006-008; RN-027; RNF-050, 052, 096.
- **Pruebas:** repositorio y API (solo activos; precio solo si existe; `CHECK`).
- **Compruebas:** `curl.exe http://localhost:8080/api/v1/services` devuelve los servicios activos; Swagger en `/swagger-ui.html`; en `\d catalog.services` se ven las restricciones.
- **Aprendes:** `@Entity`, `@Table(schema=…)`, `@Version`, `JpaRepository`, `@Transactional`, `@RestController`, `record`.

### Fase 3. Seguridad y peluquero
- **Objetivo:** iniciar sesión y dejar todo lo demás privado por defecto.
- **Construye:** `security.users`, `refresh_tokens`, `barber.barbers`; `InitialSetup`; login, refresh, logout; cambio de contraseña y modo restablecimiento; Argon2; JWT HS256; cookie; bloqueo cuenta+IP; límites configurables; `GET /barbers`.
- **Cubre:** UC-005, UC-013; RF-001-003, 068; RNF-070-075, 077-078, 087.
- **Pruebas:** 401 sin token, rotación y reutilización, bloqueo, 429 con `Retry-After`, cambio de contraseña.
- **Compruebas:** login devuelve `accessToken` y cookie; ruta `/admin` sin token → 401, con token no; sexto intento fallido → 429; en la base solo hay hashes.
- **Aprendes:** `SecurityFilterChain`, filtros, JWT, hash de contraseñas.

### Fase 4. Gestión del catálogo
- **Construye:** `GET/POST /admin/services`, `PUT /admin/services/{id}`; validación; rechazo de campos desconocidos; `version`.
- **Cubre:** UC-008; RF-032-036, 046; RN-006, 013; RNF-079.
- **Pruebas:** validaciones, `stale-version`, roles.
- **Compruebas:** crear y desactivar un servicio; desaparece del público. Repetir un `PUT` con `version` vieja → 409.
- **Aprendes:** Bean Validation, bloqueo optimista, `@RestControllerAdvice`.

### Fase 5. Horarios y disponibilidad
- **Objetivo:** calcular huecos.
- **Construye:** `working_hours`, `time_off_periods`, `availability_blocks` y sus endpoints (sin comprobar citas todavía); tabla `bookings` con la restricción de exclusión; cálculo de huecos como dominio puro; `GET /availability`.
- **Cubre:** UC-002; UC-009 y 010 (parte); RF-010-014, 038-041, 059; RN-001-005, 008-010; RNF-015, 034, 043. D12.
- **Pruebas:** muchas unitarias con reloj fijo (turno partido, antelaciones, **cambios de hora** de marzo y octubre); integración.
- **Compruebas:** definir tu horario y consultar una fecha; crear un bloqueo y ver desaparecer huecos.
- **Aprendes:** `timestamptz`, `time` y `ZoneId`; `tstzrange` y restricción de exclusión; pruebas unitarias.

### Fase 6. Crear reservas
- **Objetivo:** reservar sin solapamientos, desde la web y el panel.
- **Construye:** `customers`, `booking_services`, `idempotency_keys`; `POST /bookings` y `/admin/bookings`; `pg_advisory_xact_lock` (más uno por teléfono para que RN-035 aguante varios peluqueros); traducción del error `23P01`; evento `BookingCreated` con `eventId` (se publica ya; se **persiste** desde la fase 8, cuando exista quien lo escuche, y ahí se completa el paso 4 de UC-003); limpieza de claves caducadas.
- **Cubre:** UC-003, UC-012; RF-015-024, 037, 060-061, 067; RN-011-012, 026, 029, 034-035; RNF-030-033, 035, 076, 080-081, 092. D11.
- **Pruebas:** **concurrencia** (varias peticiones al mismo hueco: una 201, resto 409); la restricción sola, saltándose la aplicación; idempotencia; consentimiento.
- **Compruebas:** reservar; repetir con la misma clave → misma reserva; con otra clave → 409; `/availability` ya no ofrece el hueco.
- **Aprendes:** transacciones y aislamiento, bloqueos asesores, idempotencia, llamadas entre módulos.

### Fase 7. Conflictos de horario
- **Construye:** rechazo de horarios, descansos, vacaciones, festivos y bloqueos que pisen citas, bajo el mismo bloqueo asesor; `affected-bookings`.
- **Cubre:** UC-009, UC-010; RF-042-045, 066; RN-016, 030; RNF-036.
- **Pruebas:** rechazo; reserva simultánea a un bloqueo.
- **Compruebas:** bloquear sobre una cita → 409 con la lista.
- **Aprendes:** «comprobar y después escribir» sin carreras.

### Fase 8. Notificaciones
- **Construye:** `notifications`; esquema `events` con la tabla de Modulith (DDL v2 en Flyway); `@ApplicationModuleListener`; canal `SIMULATED`; idempotencia; borrado al completar; reenvío al arrancar **y periódico** (el de arranque no basta para los reintentos de `operaciones.md` 4); historial.
- **Cubre:** RF-051, 056-057, 063-065; RN-031-032; RNF-022-023, 032, 044.
- **Pruebas:** `@ApplicationModuleTest`: evento duplicado, fallo y reintento, `SKIPPED`.
- **Compruebas:** reservar y ver la notificación en el historial; `events.event_publication` queda vacía; los logs no muestran nombre ni teléfono.
- **Aprendes:** eventos transaccionales, entrega «al menos una vez», tareas `@Scheduled`.

### Fase 9. Gestionar reservas
- **Construye:** listado paginado y detalle; cambios de fecha, duración y estado; sus eventos y avisos.
- **Cubre:** UC-006, 007, 011; RF-025-031, 047-049, 052-053; RN-006-007, 015, 017, 020, 023, 033, 036; RNF-053, 055. D13. `from` y `to` serán fechas de Madrid, ambas incluidas.
- **Pruebas:** transiciones, solapamientos, `version`, paginación.
- **Compruebas:** mover, alargar, cancelar y cerrar citas; ver los avisos generados.
- **Aprendes:** `Pageable`, consultas sin el problema N+1, máquina de estados.

### Fase 10. Recordatorios y asistencia
- **Construye:** programación y envío; `attendance_tokens`; «emitir enlace» (URL base configurable, token tras `#`); `POST /attendance-confirmations`.
- **Cubre:** UC-004; RF-054-055, 058, 062; RN-018-021, 024, 028; RNF-024. D14, D15.
- **Pruebas:** token válido, caducado e inválido; recordatorio tardío; cita cancelada.
- **Compruebas:** crear desde el panel o con reloj ajustado, leer el enlace en el historial y confirmar → 204 y `CONFIRMED`.
- **Aprendes:** tokens de un solo valor guardados como hash.

### Fase 11. Datos personales
- **Construye:** exportación y supresión; tarea de anonimización (desactivada sin plazo); `CustomerDataExpired`.
- **Cubre:** RNF-083-085.
- **Pruebas:** anonimización y vaciado de textos.
- **Compruebas:** suprimir un cliente y ver `name` y `phone` a `NULL`.
- **Aprendes:** `NULL` frente a restricciones únicas y `CHECK`.

### Fase 12. Endurecimiento
- **Construye:** cabeceras; máximo de 16 KB; IP desde el proxy; Problem Details en todos los casos; Trivy; exportar `openapi.yaml`; repaso de logs.
- **Cubre:** `seguridad.md`; RNF-054, 067, 079, 086, 093, 095.
- **Pruebas:** seguridad completa.
- **Compruebas:** cabeceras con `curl.exe -i`; petición grande rechazada.
- **Aprendes:** cabeceras HTTP de seguridad.

### Fase 13. Despliegue
- **Construye:** `Dockerfile` (Temurin 21); Compose con Caddy; imagen en GitHub Actions; copias con `pg_dump`, `age` y `rclone`; restauración; k6.
- **Cubre:** RNF-010-014, 020-021, 060-068; ADR-0003 y 0004.
- **Pruebas:** carga y restauración (`plan-de-pruebas.md` 3 y 4).
- **Compruebas:** levantar todo en local, restaurar una copia y pasar k6. Los 10 peluqueros ficticios se crean con un script de datos y k6 envía `barberId`.
- **Aprendes:** imágenes, proxy inverso, copias cifradas.
- **Antes de producción necesitas:** VPS, proveedor de copias (ADR), plazo de conservación y textos legales.

---

## 7. Riesgos y otros huecos de `docs/`

| Tema | Detalle | Tratamiento propuesto |
|---|---|---|
| RN-022 y varios peluqueros | «Cualquiera» con más de uno no se implementa aún, pero RNF-015 prepara el modelo | Con uno se asigna ese; con varios sin `barberId` → 400 hasta implementar RN-022 |
| Códigos no catalogados | 405, 415 y cuerpo de más de 16 KB no están en `diseno-api.md` 3.2 | Problem Details; exceso de tamaño como `validation-error`. Se anota en la fase 12 |
| Exportación (RNF-083) | `appointment` no puede leer las notificaciones | Exporta cliente y reservas; confirmar con asesoramiento legal |
| Cookie `Secure` en local | Sin HTTPS algunos clientes no la devuelven | Comprobar en la fase 3 con `localhost` |
| Mismo dominio panel/API | `SameSite=Strict` condiciona el futuro frontend | Ya recogido en `docs/` |
| Límites en memoria | Se pierden al reiniciar; no valen con varias instancias | Aceptado en `docs/` |
| Versiones muy nuevas | Boot 4, Jackson 3, Testcontainers 2: muchos ejemplos de internet son antiguos | Comprobar nombres en la documentación oficial |
| Matriz de Modulith | La web oficial no lista 2.1; la compatibilidad la deduzco de sus POM | Se confirma en la fase 1 |
| Datos del propio `docs/` | Los documentos siguen en «Borrador» aunque el diseño se considera cerrado | Opcional: marcarlos como aprobados |

---

## 8. Skills

**No he instalado ni ejecutado ninguna.**

### Que ya tienes

| Skill | Para qué | Origen | Riesgo |
|---|---|---|---|
| `postgresql-table-design` | Revisar migraciones | `~/.claude/skills` | Prefiere claves `bigint`; `docs/` manda `uuid` |
| `tdd` | Reglas de dominio (fases 5, 6, 9) | `~/.claude/skills` | Cita una skill que no tienes (`codebase-design`) |
| `architecture-decision-records` | ADR nuevas | `~/.claude/skills` | Usar `plantilla.md`, no sus plantillas |
| `/code-review`, `/security-review` | Revisar cada fase | Incluidas en Claude Code | Dependen de Git: hacer D1 antes |

De estas he mirado el inicio de `SKILL.md` y buscado comandos y enlaces; no he leído cada archivo entero.

### Externas (revisión parcial)

| Repositorio | Contenido | Riesgo | Recomiendo |
|---|---|---|---|
| [piomin/claude-ai-spring-boot](https://github.com/piomin/claude-ai-spring-boot) (Apache-2.0, ~1.500 estrellas, activo) | Skills de JPA y calidad, orientadas a Boot 4 | El paquete completo trae agentes y guías de Kafka y CQRS que contradicen el diseño | Evaluar solo `jpa-patterns` en la fase 2, leyéndola entera y copiando un commit concreto |
| [sivaprasadreddy/sivalabs-agent-skills](https://github.com/sivaprasadreddy/sivalabs-agent-skills) (MIT) | Guías genéricas | Aporta poco sobre `docs/`; incluye un script Python | No |
| [decebals/claude-code-java](https://github.com/decebals/claude-code-java) (MIT) | Skills de Java | Scripts que tocan la configuración y MCP | No |

---

## 9. Cambios pendientes en otros documentos

Los cambios de D11 a D15 se aplican a sus documentos (subiendo versión) al empezar la fase que los usa, no antes.

---

## 10. Desviaciones respecto al plan (fase 1)

Registradas en la versión 0.2 (15/12/2026). Ninguna cambia una decisión de `docs/01` a `docs/07`.

| Tema | Plan | Realidad | Motivo |
|---|---|---|---|
| `config` y Modulith | «Se excluye de la verificación de módulos» | `ModularityTest` usa `ApplicationModules.of(..., predicado)` que ignora `..config..`. Además, 2 reglas ArchUnit: los módulos no importan `config` y `config` no importa módulos | `config` no es módulo (RNF-040) y esa frontera también debe vigilarse |
| Dependencias de prueba | `spring-boot-testcontainers`, `testcontainers-junit-jupiter` y los `-test` de data-jpa, flyway y actuator | No se añaden. Un contenedor único (`TestDatabase`) y `@DynamicPropertySource` | Hace falta registrar dos cuentas distintas (migración y ejecución), cosa que `@ServiceConnection` no permite. Los `-test` se añadirán si algún test los necesita |
| `SecurityFilterChain` | Cadena mínima | Vive en `security/infrastructure/SecurityConfig` (arquitectura.md 2.2, regla 4); incluye un `UserDetailsService` que nunca encuentra usuarios, para que Boot no genere contraseñas en el log | Cumplir `docs/` y RNF-065 |
| Pruebas ArchUnit | 4 reglas | Las 4 más las 2 de `config`, con `failOnEmptyShould=false` y una prueba que las ejecuta contra clases de ejemplo incorrectas (`src/test/java/fixtures`) | Aún no hay clases en las capas: sin esa prueba las reglas pasarían vacías |
| Migración | `V001__security_…` (ejemplo de estructura) | `V001__base_crear_esquemas_y_extension.sql`: extensión, siete esquemas y permisos de la cuenta de ejecución | Es la base común a todos los módulos |
| Roles | Script de roles | Se ejecuta con `psql -v` y `bash` (`set -eo pipefail`, finales de línea LF fijados en `.gitattributes`) | Evita inyección en contraseñas y fallos por CRLF |

## 11. Decisiones de implementación de la fase 2

Registradas en la versión 0.3. Aprobadas por el usuario antes de escribir el código. Ninguna cambia `docs/01` a `docs/07`.

| # | Decisión | Resolución |
|---|---|---|
| E1 | Datos de ejemplo en desarrollo | Migración repetible `R__dev_catalog_services.sql` en `db/devdata`, cargada solo con el perfil `dev`. Una versionada `V9xx` haría fallar la validación de Flyway al añadir migraciones posteriores |
| E2 | `created_at` y `updated_at` | Los informa la aplicación con el `Clock` inyectado; sin `DEFAULT` en la base |
| E3 | Respuesta de `GET /services` | Lista simple `[{id, name, durationMinutes, price}]`, `price` omitido si no existe, orden alfabético por nombre |
| E4 | OpenAPI y Swagger UI | springdoc 3.2.1, desactivados por defecto, activos y abiertos en seguridad solo con el perfil `dev` (RNF-096) |
| E5 | Nombre de la entidad | `HairService`; tabla `catalog.services` |
