# NV-73 — Negocio: cupo por hora, cobros, documentos e insignia del Sello

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 55_NegHoras (cupo por día), 57_NegCobros, 58_NegPerfil (estado de documentos) y 51_NegResenas (Sello). Rama `feat/nv-73-negocio-cupo-cobros`. **Sin ejecutar.**

## 1. Objetivo

Terminar las pantallas del negocio que hoy se ven pero no leen todos sus datos reales.

## 2. Alcance / No-alcance

### Lo que se vio

55 guarda la capacidad, pero no la tabla de cupo por hora; 57 no lista los cobros (`GET /negocios/{id}/cobros`, nv-93 del backend); 58 no muestra el estado de los documentos; la insignia del Sello no se descarga.

### Historias y criterios de aceptación

- [ ] 55_NegHoras muestra y edita el cupo por día y hora con su afluencia (`GET`/`PUT /negocios/{id}/cupo` con `If-Match`).
- [ ] 57_NegCobros lista los cobros con anticipo, reembolsos, comisión y neto, con filtros de fechas y estado (`GET /negocios/{id}/cobros`, paginado).
- [ ] 58_NegPerfil muestra qué documentos se subieron y su estado (`GET /negocios/{id}/documentos`, solo metadatos).
- [ ] Con Sello, 51_NegResenas ofrece «Descargar insignia» (`GET .../sello/insignia?formato=svg`).

### No-alcance

- Descargar el documento en sí (la app no lo necesita).
- Reportes mensuales en PDF.

### Estados

Cargando, vacío (sin cobros, sin cupo), conflicto de versión (409) y error.

### Depende de

Cobros activos en staging para ver filas en 57 (backend nv-95 y nv-98).

## 3. Contratos (API y navegación)

- `GET` y `PUT /api/v1/negocios/{id}/cupo` (`If-Match`).
- `GET /api/v1/negocios/{id}/cobros?cursor=&limite=&desde=&hasta=&estado=`.
- `GET /api/v1/negocios/{id}/documentos`.
- `GET /api/v1/negocios/{id}/sello/insignia?formato=svg`.

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`CapacityGridDto`, `PayoutDto`, `DocumentMetaDto` en `feature/business`. Sin Room.

## 5. Seguridad y privacidad

Solo el dueño. Los montos se muestran, no se registran. La insignia se guarda con el selector de archivos del sistema.

## 6. Tests / Gates

- Unit: ViewModels de cupo (editar, 409), cobros (paginación, filtros) y documentos.
- Data: repositorios de negocio con MockWebServer.
- Security: `ArchitectureTest` y `SourceSecurityTest`.
- Teléfono: Café Prueba QA contra staging.

## 7. Plan de entrega

Un PR: "feat(nv-73): negocio: cupo por hora, cobros, documentos e insignia del Sello". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
