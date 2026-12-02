# NV-68 — Pagar el anticipo de una reserva

> Implementada el 2026-12-01 en `feat/nv-68-pago-anticipo`; falta la prueba en teléfono y la firma. Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. Contrato, DTO y repositorio
- [x] 3. ViewModel y pantalla
- [ ] 4. Compuertas y prueba en teléfono (compuertas locales verdes; teléfono pendiente: `docs/pruebas-telefono.md` #44)
- [ ] 5. `Memoria.md` y `docs/avance.md` (`Memoria.md` al día; `docs/avance.md` cambia cuando se pruebe en teléfono)

## T2 — Pruebas
- [x] Unit: ViewModel y mapeos (`PaymentViewModelTest`, `ReservationsViewModelsTest`).
- [x] Integración: Data con MockWebServer (`ReservationsIntegrationTest`).
- [x] Seguridad: Security: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
