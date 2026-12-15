# Seguridad
## Sistema de gestión de reservas para peluquería

**Versión:** 0.1
**Estado:** Borrador
**Última actualización:** 10/12/2026

Complementa los requisitos RNF-070 a RNF-087. No repite lo ya definido en otros documentos:

| Tema | Dónde |
|---|---|
| Autenticación, tokens y contraseñas | `04-api/diseno-api.md`, apartado 5 |
| Límites de peticiones y bloqueo | RNF-072, RNF-077 |
| Datos personales y anonimización | `02-diseno/modelo-de-datos.md`, apartado 5 |
| Cuentas de base de datos | `02-diseno/modelo-de-datos.md`, apartado 4 |

---

## 1. Configuración web

- Web, panel y API se sirven en el mismo dominio, tras el proxy inverso. En producción no se habilita CORS.
- Cabeceras: `Strict-Transport-Security`, `X-Content-Type-Options: nosniff`, bloqueo de marcos, `Referrer-Policy: no-referrer` y `Cache-Control: no-store` en respuestas con datos.
- Sin protección CSRF adicional: la API usa `Authorization: Bearer` y la cookie es `SameSite=Strict`.
- La IP del cliente solo se toma de la cabecera que añade el proxy propio.
- El token de confirmación va en el enlace tras `#`, para que no quede en los registros del servidor.
- Las peticiones admiten 16 KB como máximo.

## 2. Secretos

- En un fichero de la VPS con permisos restringidos, fuera de Git (RNF-065).
- La contraseña inicial del peluquero se borra tras el primer arranque.

## 3. Dependencias (RNF-086)

- Dependabot, y Trivy para dependencias e imagen Docker.
- Las acciones de GitHub se fijan por hash de commit, no por etiqueta.

## 4. Amenazas y riesgos

| Amenaza | Tratamiento | Riesgo que queda |
|---|---|---|
| Llenar la agenda con reservas falsas | Límite por IP (RNF-077) y máximo de 3 citas futuras por teléfono desde la web (RN-035) | Se pueden inventar teléfonos y cambiar de IP. |
| Averiguar si un teléfono tiene citas, a partir del límite anterior | Límite por IP | Solo revela que se alcanzó el máximo. |
| Reservar con el teléfono de otra persona, activando WhatsApp | Ninguno mientras el envío sea simulado | **Antes de usar un proveedor real hay que verificar el teléfono.** |

---

## Control de versiones

| Versión | Fecha | Descripción |
|---|---|---|
| 0.1 | 10/12/2026 | Configuración web, secretos, dependencias y amenazas. |
