# NV-83 — Recuerdo del plan y editar o borrar momentos y postales

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 73_Album, 74_RecPlan y 75_PostalVer (eliminar). Rama `feat/nv-83-recuerdo-plan`. **Sin ejecutar.**

## 1. Objetivo

Que el usuario genere el recuerdo de un plan pasado y administre lo que publicó.

## 2. Alcance / No-alcance

### Lo que se vio

La app lista recuerdos, pero no genera ni borra el de un plan (`GET`/`POST /planes/{id}/recuerdo`, `DELETE /recuerdos/{id}`), ni edita o borra momentos (`PATCH`/`DELETE /momentos/{id}`) o postales (`PATCH /postales/{id}`).

### Historias y criterios de aceptación

- [ ] En un plan pasado, «Crear recuerdo» genera 74_RecPlan; repetirlo lo regenera.
- [ ] 74_RecPlan permite borrar el recuerdo (las postales se quedan).
- [ ] Mis momentos tienen «Editar texto» y «Borrar»; 75_PostalVer edita texto y estilo.

### No-alcance

- Video del recuerdo.

### Estados

Generando, sin recuerdo (404), borrado y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET` y `POST /api/v1/planes/{id}/recuerdo`; `DELETE /api/v1/recuerdos/{id}`.
- `PATCH` y `DELETE /api/v1/momentos/{id}`; `PATCH /api/v1/postales/{id}`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Se reutilizan los DTO de recuerdo, momento y postal. Sin Room.

## 5. Seguridad y privacidad

Solo el autor edita o borra; el texto editado pasa por la moderación del servidor.

## 6. Tests / Gates

- Unit: ViewModels de recuerdo y de edición.
- Data: `MemoriesRepositoryImplTest` y repositorio social con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: QA A con un plan pasado.

## 7. Plan de entrega

Un PR: "feat(nv-83): recuerdo del plan y editar o borrar momentos y postales". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
