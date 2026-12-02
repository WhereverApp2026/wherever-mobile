# NV-87 — Mensajes directos: lista de conversaciones, borrar y reaccionar

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Mixto: parte con frame en Figma y parte alcance nuevo.** Frames: ChatAmigo (Figma) y 44_MisGrupos («mensajes recientes»); borrar y reaccionar no tienen frame. Rama `feat/nv-87-mensajes-directos`. **Sin ejecutar.**

## 1. Objetivo

Que el usuario encuentre sus conversaciones sin pasar por el perfil del amigo y pueda borrar o reaccionar a un mensaje.

## 2. Alcance / No-alcance

### Lo que se vio

La app abre una conversación desde el perfil, pero no lista `GET /conversaciones` ni borra o reacciona.

### Historias y criterios de aceptación

- [ ] 44_MisGrupos agrega «Mensajes» con las conversaciones y `no_leidos`.
- [ ] Mantener presionado un mensaje propio permite borrarlo; cualquier mensaje permite reaccionar (lista fija de emojis).

### No-alcance

- Mensajes de voz y adjuntos de archivo.

### Estados

Sin conversaciones, mensaje borrado y error.

### Depende de

Visto bueno de diseño de Jorge para borrar y reaccionar.

## 3. Contratos (API y navegación)

- `GET /api/v1/conversaciones`.
- `DELETE /api/v1/conversaciones/{id}/mensajes/{mid}`.
- `PUT /api/v1/conversaciones/{id}/mensajes/{mid}/reacciones`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Se reutiliza `ConversationDto`. Sin Room.

## 5. Seguridad y privacidad

Lo borrado no se guarda ni en el servidor ni en la app.

## 6. Tests / Gates

- Unit: ViewModels de lista, borrar y reaccionar.
- Data: `DirectChatRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: QA A y QA B.

## 7. Plan de entrega

Un PR: "feat(nv-87): mensajes directos: lista de conversaciones, borrar y reaccionar". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
