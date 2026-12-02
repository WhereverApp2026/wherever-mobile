# NV-69 — Reservar todo un plan

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 39_Plan (CTA de reservar), `Plan · Paseo familiar` y 45_GrupoChat (tarjeta de reserva). Rama `feat/nv-69-reservar-plan`. **Sin ejecutar.**

## 1. Objetivo

Que el dueño de un plan reserve de una vez todas las paradas que aceptan reservas, en lugar de ir lugar por lugar.

## 2. Alcance / No-alcance

### Lo que se vio

La API tiene `POST /planes/{id}/reservas`; la app solo reserva desde la ficha de cada lugar.

### Historias y criterios de aceptación

- [ ] En 39_Plan, «Reservar el plan» manda `POST /planes/{id}/reservas` con `Idempotency-Key` y `{personas?, nota?}` (por omisión, las personas del plan).
- [ ] La app muestra el resultado por parada (`resultados[{parada_id, negocio_id, estado, reserva}]`): reservada, sin cupo, no acepta reservas o error.
- [ ] Las paradas con anticipo quedan apartadas y ofrecen «Pagar anticipo» (nv-68).
- [ ] En 45_GrupoChat, la tarjeta de reserva del plan abre el mismo resumen.

### No-alcance

- Reservar paradas sueltas (ya existe desde la ficha).
- Pagar varios anticipos en un solo cobro.

### Estados

Enviando, resultado mixto (algunas reservadas y otras no), todo reservado, error y sin red.

### Depende de

nv-68 para pagar los anticipos que resulten.

## 3. Contratos (API y navegación)

- `POST /api/v1/planes/{id}/reservas` con `Idempotency-Key` → `{resultados[...]}`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`PlanBookingResultDto` y su estado de UI en `feature/plans`. Sin Room.

## 5. Seguridad y privacidad

Solo el dueño del plan lo reserva (la API responde 403 a los demás y la app oculta el botón). `Idempotency-Key` nuevo por intento.

## 6. Tests / Gates

- Unit: ViewModel con resultado mixto, total y error.
- Data: repositorio con MockWebServer (cabecera y cuerpo).
- Security: `ArchitectureTest`, `SourceSecurityTest`; el botón no aparece para quien no es dueño.
- Teléfono: plan de 3 paradas con una sin reservas contra staging.

## 7. Plan de entrega

Un PR: "feat(nv-69): reservar todo un plan". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
