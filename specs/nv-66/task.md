# NV-66 — Anticipo por persona en Horas y cupo

> Hecho el 2026-12-01 en `feat/nv-66-anticipo-horas` (sale de `main`); probado en teléfono (`docs/pruebas-telefono.md` #47). Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-66/spec.md` (borrador)
- [x] 2. `CapacityConfig.depositPerPerson`, lectura y `PUT`
- [x] 3. ViewModel: encender, apagar, monto y `cobros_no_activos`
- [x] 4. 55_NegHoras: tarjeta de anticipo y captura
- [x] 5. Compuertas y prueba en teléfono
- [x] 6. `Memoria.md` y `docs/revision-jorge.md`

## T2 — Pruebas
- [x] Unit: `CouponsAndCapacityViewModelsTest`.
- [x] Integración: Data: `BusinessCouponsRepositoryImplTest`.
- [x] Seguridad: Security: `SourceSecurityTest` y `ArchitectureTest` verdes.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
