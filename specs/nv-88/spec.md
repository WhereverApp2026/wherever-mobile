# NV-88 — Administrar grupo

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo con diseño validado por Osmar (canvas «Wherever — Maqueta móvil», pantallas 112 a 122).** Frames: [119. Administrar grupo](https://claude.ai/artifact/So86VbAX195mM3roaK9WGA#artboard-GrupoAdmin). Rama `feat/nv-88-grupos-administrar`. **Sin ejecutar.**

## 1. Objetivo

Dar al organizador las acciones de administración que la API ya tiene, con el diseño validado.

## 2. Alcance / No-alcance

### Lo que se vio

La app no renombra, no quita integrantes ni borra el grupo. Osmar validó 119 («Solo el organizador ve esto»).

### Historias y criterios de aceptación

- [ ] Desde 46_Grupo, el organizador abre 119: nombre del grupo editable (`PATCH /grupos/{id}` con `If-Match`).
- [ ] Lista de integrantes con su rol; «Quitar» a uno pide confirmación (`DELETE .../integrantes/{usuario_id}`).
- [ ] «Agregar» invita amigos (`POST /planes/{id}/invitaciones`, nv-75).
- [ ] «Salir del grupo» para quien no organiza (`DELETE .../integrantes/yo`) y «Eliminar grupo» para el organizador (`DELETE /grupos/{id}` con `If-Match`); con saldos de la Vaca sin liquidar la API responde 409 `saldos_pendientes` y la app lo explica.

### No-alcance

- Transferir la organización del grupo.
- Permisos y plan sorpresa (sin diseño).

### Estados

Confirmar quitar o eliminar, saldos pendientes (409), conflicto de versión y error.

### Depende de

nv-75 para «Agregar».

## 3. Contratos (API y navegación)

- `PATCH /api/v1/grupos/{id}` y `DELETE /api/v1/grupos/{id}` (`If-Match`).
- `DELETE /api/v1/grupos/{id}/integrantes/{usuario_id}` y `.../integrantes/yo`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

### Diferencias con el diseño (decisión de Osmar, 2026-12-02: lo que la API no tiene queda fuera)

- **Fuera:** permisos `ver`/`editar` y plan sorpresa. La API los tiene, pero 119 no los muestra.
- **Se adapta:** 119 muestra «Salir del grupo» al organizador y la API se lo prohíbe (422); el organizador solo ve «Eliminar grupo».

## 4. Modelo de datos

Se reutiliza `GroupDto`. Sin Room.

## 5. Seguridad y privacidad

Solo el organizador ve 119; la API responde 403 a los demás.

## 6. Tests / Gates

- Unit: ViewModel de 119 (renombrar, quitar, eliminar con saldos).
- Data: `GroupsRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`; un integrante no llega a 119.
- Teléfono: grupo de QA A, B y C.

## 7. Plan de entrega

Un PR: "feat(nv-88): administrar grupo". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
