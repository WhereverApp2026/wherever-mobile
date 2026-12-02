# NV-78 — Lugar: amigos que fueron y galería de postales

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 33_Detalle (amigos) y `Detalle · *`. Rama `feat/nv-78-lugar-amigos-postales`. **Sin ejecutar.**

## 1. Objetivo

Que la ficha del lugar muestre qué amigos lo tienen en un plan y las postales públicas de sus clientes.

## 2. Alcance / No-alcance

### Lo que se vio

33_Detalle tiene el bloque de amigos y fotos, pero la app no llama `GET /lugares/{id}/amigos` ni `GET /lugares/{id}/postales`.

### Historias y criterios de aceptación

- [ ] 33_Detalle muestra avatares y conteo de amigos (`degradado` oculta el bloque sin error).
- [ ] La galería abre las postales públicas paginadas.

### No-alcance

- Subir fotos del lugar desde la ficha.

### Estados

Sin amigos, sin postales, degradado y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET /api/v1/lugares/{id}/amigos`.
- `GET /api/v1/lugares/{id}/postales`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`PlaceFriendsDto`; postales con el DTO existente. Sin Room.

## 5. Seguridad y privacidad

Solo amigos aceptados; la API filtra cuentas no activas y bloqueos.

## 6. Tests / Gates

- Unit: ViewModel del detalle con y sin amigos, y degradado.
- Data: `PlacesRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: QA A con un plan en Café Madero; QA B abre la ficha.

## 7. Plan de entrega

Un PR: "feat(nv-78): lugar: amigos que fueron y galería de postales". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
