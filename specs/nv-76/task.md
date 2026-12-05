# NV-76 — Votaciones: crear y «Falta tu voto»

> Implementada el 2026-12-05; falta el teléfono (#73) y la firma. Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. Contrato, DTO y repositorio
- [x] 3. ViewModel y pantalla
- [ ] 4. Compuertas y prueba en teléfono (compuertas en verde; teléfono pendiente, #73)
- [x] 5. `Memoria.md` (sin cambio en `docs/avance.md`: 48_Votar y 11_InicioAmigos ya contaban)

## T2 — Pruebas
- [x] Unit: `CreateVoteViewModelTest` y «Falta tu voto» en `FeedViewModelsTest`.
- [x] Integración: `GroupsIntegrationTest` con MockWebServer.
- [x] Seguridad: `SourceSecurityTest`, `ArchitectureTest` y `GroupsSecurityTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
