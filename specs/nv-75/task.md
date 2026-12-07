# NV-75 — Invitar a un plan, abrir un plan compartido y unirse por enlace

> Implementada el 2026-12-04. Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. Contrato, DTO y repositorio
- [x] 3. ViewModel y pantalla
- [ ] 4. Compuertas y prueba en teléfono
- [x] 5. `Memoria.md` (sin cambio en `docs/avance.md`: 42_Compartir ya contaba desde 2026-11-29)

## T2 — Pruebas
- [x] Unit: ViewModel y mapeos (`SharedPlanCodeTest`, `SharedPlanViewModelTest`, `PlansViewModelsTest`).
- [x] Integración: Data con MockWebServer (`SharedPlansIntegrationTest`, `GroupsIntegrationTest`).
- [x] Seguridad: Security: `SourceSecurityTest`, `ArchitectureTest` y `SharedPlanSecurityTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
