# NV-72 — Negocio: canjear cupones en el mostrador, estadísticas y borrar

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 50_NegCheckin (código), 53_NegCupones (activos, programados y terminados) y 56_NegStats. Rama `feat/nv-72-negocio-cupones-mostrador`. **Sin ejecutar.**

## 1. Objetivo

Que el negocio canjee el cupón que muestra el cliente, vea cómo le va a cada cupón y pueda borrar uno.

## 2. Alcance / No-alcance

### Lo que se vio

El cliente ya genera el código de canje (`POST /mis-cupones/{id}/canjear`), pero el negocio no tiene dónde validarlo.

### Historias y criterios de aceptación

- [ ] En 50_NegCheckin, escanear o teclear un código de cupón llama `POST /negocios/{id}/cupones/validar` con `{codigo}`; válido muestra el cupón, `repetido` lo avisa.
- [ ] Los motivos de 409 (`ya_usado`, `vencido`, `otro_negocio`, `fuera_de_horario`, ...) se muestran con textos propios.
- [ ] En 53_NegCupones, cada cupón abre sus estadísticas (`GET .../cupones/{cid}/estadisticas`): vistas, guardados y canjes por día, 30 días por omisión.
- [ ] «Borrar cupón» pide confirmación y llama `DELETE .../cupones/{cid}`.

### No-alcance

- Editar un cupón ya publicado (lo resuelve nv-37).
- Exportar estadísticas.

### Estados

Validando, válido, repetido, rechazado por motivo, cargando estadísticas, sin datos y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `POST /api/v1/negocios/{id}/cupones/validar` → 200 `{valido, cupon, repetido?}` o 409 `{valido: false, motivo}`.
- `GET /api/v1/negocios/{id}/cupones/{cid}/estadisticas?desde=&hasta=`.
- `DELETE /api/v1/negocios/{id}/cupones/{cid}`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`CouponValidationDto`, `CouponStatsDto` en `feature/business`. Sin Room.

## 5. Seguridad y privacidad

Solo el dueño del negocio (403 a los demás). El código de canje no se guarda ni se registra.

## 6. Tests / Gates

- Unit: ViewModel de canje (válido, repetido, cada motivo) y de estadísticas.
- Data: `BusinessCouponsRepositoryImplTest` para validar, estadísticas y borrar.
- Security: `ArchitectureTest` y `SourceSecurityTest`; el código no aparece en logs.
- Teléfono: QA B genera un código y Café Prueba QA lo canjea.

## 7. Plan de entrega

Un PR: "feat(nv-72): negocio: canjear cupones en el mostrador, estadísticas y borrar". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
