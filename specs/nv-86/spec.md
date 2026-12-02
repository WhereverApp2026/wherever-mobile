# NV-86 — Eventos: crear, editar, cancelar y detalle

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo: sin frame en Figma.** Frames: Ninguno. Inicio ya muestra eventos (`GET /eventos`); el detalle y la edición se diseñan nuevos. Rama `feat/nv-86-eventos`. **Sin ejecutar.**

## 1. Objetivo

Que el negocio publique eventos y el cliente abra su detalle.

## 2. Alcance / No-alcance

### Lo que se vio

La app lista eventos en Inicio, pero no abre `GET /eventos/{id}` ni crea, edita o borra.

### Historias y criterios de aceptación

- [ ] Tocar un evento en Inicio abre su detalle (título, fecha, lugar, precio y foto).
- [ ] El comerciante crea un evento de su negocio desde 48_NegPanel; lo edita con `If-Match`, lo cancela (`estado: cancelado`) o lo borra.

### No-alcance

- Venta de boletos.
- Eventos de usuarios sin negocio.

### Estados

Borrador, en revisión, publicado, cancelado y error.

### Depende de

Visto bueno de diseño de Jorge.

## 3. Contratos (API y navegación)

- `GET /api/v1/eventos/{id}`.
- `POST`, `PATCH` y `DELETE /api/v1/eventos[/{id}]`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`EventDto` ampliado. Sin Room.

## 5. Seguridad y privacidad

Solo quien lo creó o el dueño del negocio edita; textos moderados en el servidor.

## 6. Tests / Gates

- Unit: ViewModels de detalle y edición.
- Data: repositorio con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: Café Prueba QA publica un evento.

## 7. Plan de entrega

Un PR: "feat(nv-86): eventos: crear, editar, cancelar y detalle". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
