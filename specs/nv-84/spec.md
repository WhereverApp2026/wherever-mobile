# NV-84 — Búsqueda: autocompletar, conteo de filtros, recientes y buscar en favoritos

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 19_Buscar, 31_Filtros («Ver N lugares») y 35_Favoritos. Rama `feat/nv-84-buscar-filtros`. **Sin ejecutar.**

## 1. Objetivo

Que buscar sea más rápido y que los filtros digan cuántos lugares quedan antes de aplicarlos.

## 2. Alcance / No-alcance

### Lo que se vio

La app no usa `GET /lugares/autocompletar`, `GET /lugares/conteo`, `DELETE /lugares/recientes` ni `GET /favoritos/buscar`.

### Historias y criterios de aceptación

- [ ] 19_Buscar sugiere lugares desde 2 letras (con espera de 300 ms) con `lugares/autocompletar`.
- [ ] 31_Filtros actualiza «Ver N lugares» con `lugares/conteo` al cambiar un filtro.
- [ ] «Borrar vistos» en 19_Buscar llama `DELETE /lugares/recientes`.
- [ ] 35_Favoritos tiene buscador con `favoritos/buscar`.

### No-alcance

- Búsqueda por significado (nv-89).

### Estados

Sin sugerencias, conteo aproximado (`exacto: false`) y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET /api/v1/lugares/autocompletar`.
- `GET /api/v1/lugares/conteo`.
- `DELETE /api/v1/lugares/recientes`.
- `GET /api/v1/favoritos/buscar`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

DTO de sugerencia y conteo. Sin Room.

## 5. Seguridad y privacidad

El texto de búsqueda no se registra en logs.

## 6. Tests / Gates

- Unit: espera y cancelación del autocompletado; conteo al cambiar filtros.
- Data: `PlacesRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: buscar «caf» en Tula.

## 7. Plan de entrega

Un PR: "feat(nv-84): búsqueda: autocompletar, conteo de filtros, recientes y buscar en favoritos". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
