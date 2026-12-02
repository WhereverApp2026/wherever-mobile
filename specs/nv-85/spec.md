# NV-85 — Menú del negocio

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo: sin frame en Figma.** Frames: Ninguno. Se diseña con los componentes de 58_NegPerfil y 33_Detalle; Jorge confirma el diseño. Rama `feat/nv-85-menu-negocio`. **Sin ejecutar.**

## 1. Objetivo

Que el negocio publique su menú y el cliente lo vea en la ficha del lugar.

## 2. Alcance / No-alcance

### Lo que se vio

La API tiene el menú (`POST`/`PATCH`/`DELETE /negocios/{id}/menu`, `GET /lugares/{id}/menu`) y la app no lo usa.

### Historias y criterios de aceptación

- [ ] 58_NegPerfil abre «Menú»: secciones y platillos con nombre, descripción, precio en pesos, etiquetas y foto.
- [ ] Agregar, editar (con `If-Match`) y borrar platillos.
- [ ] 33_Detalle muestra la pestaña «Menú» con buscador y secciones.

### No-alcance

- Pedidos o pagos de platillos.

### Estados

Menú vacío, conflicto de versión (409) y error.

### Depende de

Visto bueno de diseño de Jorge (`docs/revision-jorge.md`).

## 3. Contratos (API y navegación)

- `POST`, `PATCH` y `DELETE /api/v1/negocios/{id}/menu[/{item_id}]`.
- `GET /api/v1/lugares/{id}/menu?q=&seccion=`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`MenuItemDto` y `MenuSectionDto`. Sin Room.

## 5. Seguridad y privacidad

Solo el dueño edita; textos pasan por la moderación del servidor.

## 6. Tests / Gates

- Unit: ViewModels de edición y de la pestaña.
- Data: repositorio con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: Café Prueba QA publica 3 platillos.

## 7. Plan de entrega

Un PR: "feat(nv-85): menú del negocio". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
