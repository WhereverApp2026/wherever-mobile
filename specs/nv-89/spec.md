# NV-89 — Búsqueda por significado, recomendaciones y clima

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Alcance nuevo: sin frame en Figma.** Frames: Ninguno propio; se muestra dentro de 19_Buscar y 10_Inicio. Rama `feat/nv-89-busqueda-ia`. **Sin ejecutar.**

## 1. Objetivo

Aprovechar la búsqueda por significado y las recomendaciones de la API para pedidos como «algo tranquilo para cenar».

## 2. Alcance / No-alcance

### Lo que se vio

La app usa `/inicio` (que ya trae clima y recomendaciones), pero no `GET /lugares/semantica`, `GET /recomendaciones` ni `GET /contexto/clima` por separado.

### Historias y criterios de aceptación

- [ ] 19_Buscar: si la búsqueda normal da pocos resultados, ofrece «Buscar por lo que quieres decir» con `lugares/semantica` y muestra el `aviso` de la API.
- [ ] «Ver más recomendaciones» en 10_Inicio abre la lista completa de `GET /recomendaciones` con sus razones.
- [ ] El clima se refresca con `GET /contexto/clima` al cambiar de ciudad, sin recargar todo Inicio.

### No-alcance

- Chat con IA.

### Estados

Fuente degradada (`fuente` y `aviso`), sin resultados y error.

### Depende de

Ninguna.

## 3. Contratos (API y navegación)

- `GET /api/v1/lugares/semantica`.
- `GET /api/v1/recomendaciones`.
- `GET /api/v1/contexto/clima`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

DTO de resultado semántico con `afinidad`; recomendación con `razones`. Sin Room.

## 5. Seguridad y privacidad

El texto de búsqueda no se registra; la ubicación solo va en la petición.

## 6. Tests / Gates

- Unit: ViewModels con fuente degradada y sin resultados.
- Data: `PlacesRepositoryImplTest` con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: «algo tranquilo para cenar» en Tula.

## 7. Plan de entrega

Un PR: "feat(nv-89): búsqueda por significado, recomendaciones y clima". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
