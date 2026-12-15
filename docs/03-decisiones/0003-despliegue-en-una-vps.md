# ADR-0003: Despliegue en una sola VPS con Docker

**Estado:** Aceptada
**Fecha:** 10/12/2026
**Requisitos relacionados:** RNF-014, RNF-020, RNF-060, RNF-061, RNF-068

## Contexto

El sistema atiende a una peluquería de barrio (RNF-010) y admite horas de caída.

## Factores de decisión

- **Imprescindible:** 99 % de disponibilidad mensual (RNF-020).
- **Deseable:** coste y mantenimiento bajos.

## Alternativas consideradas

### Alternativa 1: una VPS con la aplicación y PostgreSQL en Docker

- **Ventajas:** barata, sencilla y sin dependencia de un proveedor concreto.
- **Inconvenientes:** punto único de fallo; las actualizaciones del sistema y de la base de datos son manuales.

### Alternativa 2: base de datos gestionada y aplicación aparte

- **Ventajas:** copias y actualizaciones de la base de datos resueltas por el proveedor.
- **Inconvenientes:** mayor coste.

## Decisión

Se adopta la **alternativa 1**.

## Consecuencias

- **Positivas:** un solo servidor que mantener.
- **Negativas:** un fallo de la VPS detiene el servicio hasta restaurarlo (RNF-068).
- **Riesgos y puntos abiertos:** proveedor sin elegir. Con varias instancias habría que revisar los límites en memoria.
