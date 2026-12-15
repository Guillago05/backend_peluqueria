# Registro de decisiones de arquitectura (ADR)
## Sistema de gestión de reservas para peluquería

Este directorio contiene las decisiones de arquitectura con su contexto, alternativas y consecuencias. Los requisitos dicen qué debe cumplir el sistema; `02-diseno/arquitectura.md` dice cómo es; los ADR explican por qué se eligió así.

## Índice

| ADR | Título | Estado | Fecha |
|---|---|---|---|
| [0001](0001-prevencion-de-solapamientos.md) | Prevención de solapamientos de reservas y bloqueos | Aceptada | 25/11/2026 |
| [0002](0002-persistencia-de-eventos.md) | Persistencia de eventos entre módulos con Spring Modulith | Aceptada | 25/11/2026 |
| [0003](0003-despliegue-en-una-vps.md) | Despliegue en una sola VPS con Docker | Aceptada | 10/12/2026 |
| [0004](0004-copias-de-seguridad.md) | Copias de seguridad externas y cifradas | Aceptada | 10/12/2026 |

## Pendientes de redactar

| Tema | Origen |
|---|---|
| Proveedor de copias de seguridad externas | RNF-062 |
| Snapshot de servicios en cada reserva (validar con el cliente final) | RNF-035 |

## Estados

- **Propuesta:** en debate.
- **Aceptada:** decisión tomada.
- **Rechazada:** se consideró y no se adoptó.
- **Obsoleta:** ya no aplica.
- **Sustituida:** reemplazada por otra ADR, que se enlaza.

## Cómo crear una ADR

1. Copiar `plantilla.md` a `NNNN-titulo-con-guiones.md`.
2. Rellenarla. Máximo dos páginas.
3. Añadirla al índice de este archivo.
4. Enlazarla desde el documento de diseño que corresponda.

Una ADR aceptada no se edita para cambiar la decisión: se escribe otra que la sustituya y se enlazan ambas.
