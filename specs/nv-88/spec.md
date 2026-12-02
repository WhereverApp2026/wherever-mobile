# NV-88 — Grupos: borrar grupo, permisos, sorpresa y mensajes del chat

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo: sin frame en Figma.** Frames: Ninguno; se apoya en 46_Grupo y 45_GrupoChat. Rama `feat/nv-88-grupos-administrar`. **Sin ejecutar.**

## 1. Objetivo

Dar al organizador las acciones de administración que la API ya tiene.

## 2. Alcance / No-alcance

### Lo que se vio

La app no usa `DELETE /grupos/{id}`, `PATCH .../integrantes/{id}` (`permiso_plan`), `PUT .../sorpresa` ni borrar o reaccionar a mensajes del grupo.

### Historias y criterios de aceptación

- [ ] 46_Grupo: «Borrar grupo» (solo organizador) con confirmación.
- [ ] En la lista de integrantes, el organizador cambia el permiso de cada uno entre `ver` y `editar`.
- [ ] «Plan sorpresa» oculta el plan a un integrante hasta `revelar_en`.
- [ ] En 45_GrupoChat, borrar un mensaje propio y reaccionar a cualquiera.

### No-alcance

- Transferir la organización del grupo.

### Estados

Confirmar borrado, sorpresa activa, mensaje borrado y error.

### Depende de

Visto bueno de diseño de Jorge.

## 3. Contratos (API y navegación)

- `DELETE /api/v1/grupos/{id}`.
- `PATCH /api/v1/grupos/{id}/integrantes/{usuario_id}` con `{permiso_plan}`.
- `PUT /api/v1/grupos/{id}/sorpresa`.
- `DELETE` y `PUT /api/v1/grupos/{id}/mensajes/{mid}[/reacciones]`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Se reutiliza `GroupDto`. Sin Room.

## 5. Seguridad y privacidad

Solo el organizador administra; la app oculta las acciones a los demás y la API responde 403.

## 6. Tests / Gates

- Unit: ViewModels de cada acción.
- Data: `GroupsRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`; un integrante no ve las acciones.
- Teléfono: grupo de QA A, B y C.

## 7. Plan de entrega

Un PR: "feat(nv-88): grupos: borrar grupo, permisos, sorpresa y mensajes del chat". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
