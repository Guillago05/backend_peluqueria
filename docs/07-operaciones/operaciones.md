# Operaciones
## Sistema de gestión de reservas para peluquería

**Versión:** 0.2
**Estado:** Borrador
**Última actualización:** 10/12/2026

Complementa los requisitos RNF-060 a RNF-068. Los secretos se tratan en `06-seguridad/seguridad.md` y las pruebas de restauración en `05-calidad/plan-de-pruebas.md`.

---

## 1. Despliegue

- Docker Compose con tres contenedores: proxy inverso (**Caddy**), aplicación y **PostgreSQL 17**. Solo el proxy abre puertos.
- Los datos de PostgreSQL van en un volumen independiente (RNF-061).
- GitHub Actions construye la imagen con número de versión; el despliegue en la VPS se lanza a mano.
- Para volver atrás se usa la imagen anterior, así que cada migración debe seguir funcionando con ella.
- Paradas planificadas: ventana de RNF-021.

## 2. Copias de seguridad

- `pg_dump` diario a partir de las 03:00, cifrado con `age` y enviado fuera de la VPS con `rclone`.
- La VPS solo tiene la clave pública. La clave privada y una copia de los secretos se guardan en un gestor de contraseñas.
- El almacenamiento externo debe impedir que desde la VPS se borren copias.
- Retención: RNF-063.
- La misma tarea sube la lista de clientes anonimizados (solo identificador y fecha).

## 3. Restauración

1. Preparar la VPS con Docker, los secretos y la clave privada.
2. Descargar y descifrar la copia, y restaurarla.
3. Arrancar la aplicación y aplicar la lista de comprobaciones del plan de pruebas.
4. Repetir las supresiones de la lista de anonimizados más reciente, con la misma operación de supresión de la API, indicando el identificador del cliente. Si en la copia restaurada tiene citas futuras, se cancelan antes. Las pedidas después de esa copia las repite el peluquero.

Objetivos: RNF-068.

## 4. Vigilancia

- Monitor externo que consulta el endpoint de estado y avisa si la copia diaria no llega.
- Alerta de disco lleno.
- Registros con rotación.
- Notificaciones fallidas: reintento periódico, máximo 5 intentos y después `FAILED`.
- Alerta si un evento lleva más de 1 hora pendiente.

## 5. Contraseña olvidada

La aplicación se arranca en un modo de restablecimiento, que fija la contraseña nueva y cierra las sesiones. Vive en el módulo `security`, porque no afecta a ningún otro.

## 6. Puntos abiertos

- Proveedor de la VPS, del almacenamiento de copias y del monitor externo.
- Comprobar al implementar que las librerías elegidas soportan PostgreSQL 17.

---

## Control de versiones

| Versión | Fecha | Descripción |
|---|---|---|
| 0.1 | 10/12/2026 | Despliegue, copias, restauración, vigilancia y contraseña olvidada. |
| 0.2 | 10/12/2026 | Supresiones tras restaurar: por identificador de cliente. |
