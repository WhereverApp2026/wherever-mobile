# NV-77 — Perfil de otra persona: momentos, planes, reseñas e insignias

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 26_PerfilAmigo y sus variantes `PerfilAmigo · *`. Rama `feat/nv-77-perfil-persona`. **Sin ejecutar.**

## 1. Objetivo

Que las pestañas del perfil de un amigo muestren su contenido real, no solo los contadores.

## 2. Alcance / No-alcance

### Lo que se vio

La app usa `GET /personas/{id}`, pero no `.../momentos`, `.../planes`, `.../resenas` ni `.../insignias`.

### Historias y criterios de aceptación

- [ ] Las pestañas de 26_PerfilAmigo cargan cada lista paginada.
- [ ] Las insignias destacadas abren la lista completa de insignias ganadas.
- [ ] Una cuenta privada o sin amistad muestra el estado vacío del frame, sin pedir las listas.

### No-alcance

- Editar o reportar contenido ajeno desde el perfil.

### Estados

Cargando, vacío por pestaña, privado, bloqueado y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET /api/v1/personas/{id}/momentos`, `/planes`, `/resenas` e `/insignias`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

Se reutilizan los DTO de momento, plan, reseña e insignia. Sin Room.

## 5. Seguridad y privacidad

La API filtra por privacidad y bloqueo; la app no guarda el contenido ajeno.

## 6. Tests / Gates

- Unit: ViewModel por pestaña y el caso privado.
- Data: `FriendsRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: QA A ve el perfil de QA B.

## 7. Plan de entrega

Un PR: "feat(nv-77): perfil de otra persona: momentos, planes, reseñas e insignias". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
