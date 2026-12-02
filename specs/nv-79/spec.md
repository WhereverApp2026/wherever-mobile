# NV-79 — Cupones del cliente: guardar, quitar y cupones cerca

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 29_Cupones, 47_DetCupon y 31_Filtros (filtro de cupón). Rama `feat/nv-79-cupones-cliente`. **Sin ejecutar.**

## 1. Objetivo

Que el cliente guarde un cupón en su cartera, lo quite y descubra cupones cerca.

## 2. Alcance / No-alcance

### Lo que se vio

La app lista la cartera y canjea, pero no guarda (`POST /cupones/{id}/guardar`), no quita (`DELETE /mis-cupones/{id}`) ni usa `GET /cupones/cerca`.

### Historias y criterios de aceptación

- [ ] 47_DetCupon de un cupón público ofrece «Guardar»; `ya_guardado` (409) lo muestra como guardado.
- [ ] En 29_Cupones, deslizar o el menú de un cupón lo quita, con deshacer.
- [ ] 29_Cupones tiene la sección «Cerca de ti» con `GET /cupones/cerca` y la ubicación del momento.

### No-alcance

- Compartir cupones.

### Estados

Sin ubicación (oculta «Cerca de ti»), vacío, guardado, quitado y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `POST /api/v1/cupones/{id}/guardar`.
- `DELETE /api/v1/mis-cupones/{id}`.
- `GET /api/v1/cupones/cerca?lat=&lng=&radio_km=`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Se reutiliza `WalletCouponDto`. Sin Room.

## 5. Seguridad y privacidad

La ubicación solo se usa en la petición y no se guarda.

## 6. Tests / Gates

- Unit: ViewModel (guardar, ya guardado, quitar y deshacer, cerca sin permiso).
- Data: `CouponsRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: QA B con cupones de Café Prueba QA.

## 7. Plan de entrega

Un PR: "feat(nv-79): cupones del cliente: guardar, quitar y cupones cerca". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
