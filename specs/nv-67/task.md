# NV-67 — Check-in con anticipo sin pagar y horas locales en Horas y cupo

> En curso el 2026-12-01 en `fix/nv-67-checkin-anticipo-horas`. Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-67/spec.md` (borrador)
- [ ] 2. `ReservationStatus` con `bloqueada` y `expirada`
- [ ] 3. Check-in: confirmar solo `confirmada`, avisos y mensaje del 409
- [ ] 4. 55_NegHoras: turnos en la hora del negocio
- [ ] 5. Capturas, compuertas y prueba en teléfono
- [ ] 6. `Memoria.md`, `docs/revision-jorge.md` y `docs/pendientes.md`

## T2 — Pruebas
- [ ] Unit: `CheckinViewModelTest`.
- [ ] Integración: Data: `BusinessCouponsRepositoryImplTest`. `ReservationStatus` se prueba en `CheckinViewModelTest`.
- [ ] Seguridad: Security: `SourceSecurityTest` y `ArchitectureTest` verdes.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
