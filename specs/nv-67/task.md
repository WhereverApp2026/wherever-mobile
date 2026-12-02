# NV-67 — Check-in con anticipo sin pagar y horas locales en Horas y cupo

> Hecho el 2026-12-02 en `fix/nv-67-checkin-anticipo-horas`; probado en teléfono (`docs/pruebas-telefono.md` #48). Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-67/spec.md` (borrador)
- [x] 2. `ReservationStatus` con `bloqueada` y `expirada`
- [x] 3. Check-in: confirmar solo `confirmada`, avisos y mensaje del 409
- [x] 4. 55_NegHoras: turnos en la hora del negocio
- [x] 5. Capturas, compuertas y prueba en teléfono
- [x] 6. `Memoria.md`, `docs/revision-jorge.md` y `docs/pendientes.md`

## T2 — Pruebas
- [x] Unit: `CheckinViewModelTest`.
- [x] Integración: Data: `BusinessCouponsRepositoryImplTest`. `ReservationStatus` se prueba en `CheckinViewModelTest`.
- [x] Seguridad: Security: `SourceSecurityTest` y `ArchitectureTest` verdes.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
