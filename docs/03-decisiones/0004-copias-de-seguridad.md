# ADR-0004: Copias de seguridad externas y cifradas

**Estado:** Aceptada
**Fecha:** 10/12/2026
**Requisitos relacionados:** RNF-062 a RNF-065, RNF-068

## Contexto

La base de datos vive en una sola VPS (ADR-0003). Se admite perder como máximo 24 horas de datos.

## Factores de decisión

- **Imprescindible:** copias fuera de la VPS, cifradas y en otro proveedor.
- **Imprescindible:** que comprometer la VPS no permita leerlas ni borrarlas.

## Alternativas consideradas

### Alternativa 1: copia lógica diaria (`pg_dump`)

- **Ventajas:** sencilla, fácil de restaurar y de comprobar.
- **Inconvenientes:** se pierde hasta un día de datos.

### Alternativa 2: archivado continuo del registro de escritura (WAL)

- **Ventajas:** pérdida de datos de minutos.
- **Inconvenientes:** configuración y restauración más complejas de lo que exige RNF-068.

## Decisión

Se adopta la **alternativa 1**: `pg_dump` diario, cifrado con `age` con la clave pública y enviado con `rclone` a un almacenamiento que impida borrarlo desde la VPS.

## Consecuencias

- **Positivas:** cumple el objetivo de 24 horas con muy poco mantenimiento.
- **Negativas:** perder la clave privada deja las copias inservibles.
- **Riesgos y puntos abiertos:** el proveedor se elige antes de producción y se registra en otra ADR (RNF-062).
