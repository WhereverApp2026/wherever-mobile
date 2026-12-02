# NV-69 — Reservar todo un plan

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 39_Plan (CTA de reservar), `Plan · Paseo familiar` y 45_GrupoChat (tarjeta de reserva). Rama `feat/nv-69-reservar-plan`. **Implementada (2026-12-02); falta la prueba en teléfono.**

## 1. Objetivo

Que el dueño de un plan reserve de una vez todas las paradas que aceptan reservas, en lugar de ir lugar por lugar.

## 2. Alcance / No-alcance

### Lo que se vio

La API tiene `POST /planes/{id}/reservas`; la app solo reserva desde la ficha de cada lugar.

### Historias y criterios de aceptación

- [x] En 39_Plan, «Reservar el plan» manda `POST /planes/{id}/reservas` con `Idempotency-Key` y `{personas?, nota?}` (por omisión, las personas del plan).
- [x] La app muestra el resultado por parada (`resultados[{parada_id, negocio_id, estado, reserva}]`): reservada, sin cupo, no acepta reservas o error.
- [x] Las paradas con anticipo quedan apartadas y ofrecen «Pagar anticipo» (nv-68).
- [x] En 45_GrupoChat, la tarjeta de reserva del plan abre el mismo resumen.

### No-alcance

- Reservar paradas sueltas (ya existe desde la ficha).
- Pagar varios anticipos en un solo cobro.

### Estados

Enviando, resultado mixto (algunas reservadas y otras no), todo reservado, error y sin red.

### Depende de

nv-68 para pagar los anticipos que resulten.

## 3. Contratos (API y navegación)

- `POST /api/v1/planes/{id}/reservas` con `Idempotency-Key` → `{resultados[{parada_id, negocio_id, estado, reserva?, motivo?}], anticipo_total, requieren_pago}`. `estado`: `reservada`, `pendiente` (apartada, falta el anticipo), `ya_reservada`, `no_acepta_reservas`, `sin_cupo`, `fuera_de_horario` o `no_reservada` (con `motivo`).
- `GET /api/v1/reservas?cuando=proximas` (ya existente): sus reservas traen `plan_id` y `parada_id` y ponen al día el resumen.
- Navegación: `PlanBookingRoute(id, book)`.

Fuente: `docs/endpoints.md` del backend (`origin/main`, 2026-12-02), copiado a `docs/routes.md` («Contrato de reservar todo un plan»).

### Decisiones al programar

- **D-69a Dueño:** el plan sin `mi_permiso` es del dueño (`Plan.isOwner`). La API también deja reservar a un integrante con `editar`; la app lo limita al dueño, como pide §5.
- **D-69b Resumen:** la API no guarda el resultado. El último se recuerda en memoria (repositorio singleton) y se pone al día con mis reservas próximas del plan; sin red se muestra lo último. Una parada `ya_reservada` conserva la reserva que ya se conocía.
- **D-69c 39_Plan:** «Reservar el plan» abre `PlanBookingRoute(id, book = true)`, que reserva al abrir salvo que ya haya resumen; desde ahí «Reintentar» o «Reservar lo que falta», cada intento con llave nueva.
- **D-69d 45_GrupoChat:** botón «Reservar» a todo lo ancho en el plan fijado (Figma: «Ver plan» y «Reservar»), bajo «Ver plan» y «La vaca». Abre `PlanBookingRoute(id)` sin reservar; quien no es dueño ve sus reservas del plan y el aviso de que solo el dueño reserva.
- **D-69e Personas y nota:** sin campos en la pantalla; se manda `{}` y la API usa las personas del plan. El repositorio ya acepta `personas` y `nota` (≤ 140).

## 4. Modelo de datos

`PlanBookingResultDto` y su estado de UI en `feature/plans`. Sin Room.

## 5. Seguridad y privacidad

Solo el dueño del plan lo reserva (la API responde 403 a los demás y la app oculta el botón). `Idempotency-Key` nuevo por intento.

## 6. Tests / Gates

- Unit: ViewModel con resultado mixto, total y error, y reintento con llave nueva (`PlanBookingViewModelTest`); el botón no aparece para quien no es dueño (`PlansViewModelsTest`).
- Data: repositorio con MockWebServer: cabecera `Idempotency-Key`, cuerpo, resultados, `ya_reservada` y resumen desde `GET /reservas` (`PlanBookingIntegrationTest`).
- Security: `ArchitectureTest`, `SourceSecurityTest` (llave nueva por intento y ruta sin datos de reservas).
- Capturas: `reserva_del_plan_mixta_*`, `45_grupo_chat_*`, `39_plan_*` y `plan_paseo_familiar_*` (`ScreenshotTest`).
- Teléfono: plan de 3 paradas con una sin reservas contra staging. **Pendiente** (`docs/pruebas-telefono.md` #47).

## 7. Plan de entrega

Un PR: "feat(nv-69): reservar todo un plan". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-02): implementada con compuertas locales verdes; falta la prueba en teléfono y la revisión de Osmar.
