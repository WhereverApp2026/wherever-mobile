# NV-87 — Mensajes: lista de conversaciones y opciones de un mensaje

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Mixto: parte con frame en Figma y parte alcance nuevo.** Frames: ChatAmigo y 44_MisGrupos (Figma) y [118. Opciones de un mensaje](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-MensajeOpc) (diseño validado). Rama `feat/nv-87-mensajes-opciones`. **Sin ejecutar.**

## 1. Objetivo

Que el usuario encuentre sus conversaciones sin pasar por el perfil del amigo y pueda reaccionar, copiar o borrar un mensaje, en chats directos y de grupo.

## 2. Alcance / No-alcance

### Lo que se vio

La app abre una conversación desde el perfil, pero no lista `GET /conversaciones` ni borra o reacciona. Osmar validó 118.

### Historias y criterios de aceptación

- [x] ~~44_MisGrupos agrega «Mensajes» con las conversaciones y `no_leidos`.~~ Pasó a nv-93 (D-93a, Osmar 2026-12-02): la lista se abre desde el botón de Inicio.
- [ ] 118: mantener presionado un mensaje abre la hoja con la fila de reacciones, «Copiar texto» y, en los propios, «Borrar mensaje» (sin «Responder»).
- [ ] Aplica al chat directo y al de grupo (45_GrupoChat), con las rutas de cada uno.

### No-alcance

- Mensajes de voz y adjuntos de archivo.

### Estados

Sin conversaciones, mensaje borrado y error.

### Depende de

Ninguna en el backend.

## 3. Contratos (API y navegación)

- ~~`GET /api/v1/conversaciones`~~: en nv-93. Desde el backend nv-104, una cuenta borrada llega como `otro{nombre: "Usuario de Wherever"}` sin `id` ni foto (ver nv-92 D-92e y nv-93).
- `DELETE` y `PUT .../reacciones` en `/api/v1/conversaciones/{id}/mensajes/{mid}`.
- `DELETE` y `PUT .../reacciones` en `/api/v1/grupos/{id}/mensajes/{mid}`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

### Diferencias con el diseño (decisión de Osmar, 2026-12-02: lo que la API no tiene queda fuera)

- **Fuera:** «Responder» (118). La API no guarda a qué mensaje se responde.

## 4. Modelo de datos

Se reutilizan `ConversationDto` y los mensajes de grupo. Sin Room.

## 5. Seguridad y privacidad

Lo borrado no se guarda ni en el servidor ni en la app. «Copiar texto» usa el portapapeles del sistema solo al tocarlo.

## 6. Tests / Gates

- Unit: ViewModels de lista, borrar y reaccionar.
- Data: `DirectChatRepositoryImplTest` y `GroupsRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`; no se puede borrar un mensaje ajeno.
- Teléfono: QA A y QA B en chat directo y de grupo.

## 7. Plan de entrega

Un PR: "feat(nv-87): mensajes: lista de conversaciones y opciones de un mensaje". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
