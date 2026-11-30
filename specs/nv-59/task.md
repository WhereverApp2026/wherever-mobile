# NV-59 — Estados reales del negocio

> Hecho el 2026-11-29 en `fix/nv-59-estados-negocio`, pendiente de revisión. Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-59/spec.md` (borrador con evidencia)
- [x] 2. `BusinessState` con los estados de la API, `UNKNOWN` y `editable`
- [x] 3. Panel y alta con `editable`; 58_NegPerfil sin `publicado`
- [x] 4. Pruebas con los estados reales
- [x] 5. Compuertas y prueba en teléfono
- [x] 6. `Memoria.md` y `docs/pendientes.md`
- **No hacer**: tocar el backend ni aprobar negocios desde la app.

## T2 — Pruebas
- [x] Unit: `BusinessStateTest`, `BusinessHomeViewModelTest`, `BusinessOnboardingViewModelTest`.
- [x] Integración: Data: repositorios de Negocio verdes.
- [x] Seguridad: Security: `SourceSecurityTest` y `ArchitectureTest` verdes.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
