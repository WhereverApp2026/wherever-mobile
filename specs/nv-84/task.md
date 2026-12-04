# NV-84 — Búsqueda: autocompletar, conteo de filtros, recientes y buscar en favoritos

> Implementada el 2026-12-04; falta el teléfono. Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. Contrato, DTO y repositorio
- [x] 3. ViewModel y pantalla
- [ ] 4. Compuertas y prueba en teléfono (compuertas locales hechas; teléfono pendiente, #68)
- [x] 5. `Memoria.md` (sin pantallas nuevas en `docs/avance.md`)

## T2 — Pruebas
- [x] Unit: ViewModel y mapeos (`SearchViewModelTest`, `SearchFiltersViewModelsTest`).
- [x] Integración: Data con MockWebServer (`PlacesIntegrationTest`).
- [x] Seguridad: Security: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
