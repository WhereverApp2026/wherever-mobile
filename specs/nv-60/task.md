# NV-60 — Campo de hora

> Hecho el 2026-11-30, pendiente de revisión, en `fix/nv-60-campo-hora`. Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [x] 1. Spec en `specs/nv-60/spec.md` (borrador)
- [x] 2. `TimeField` compartido
- [x] 3. Usarlo en «Cerrar un horario», el cupón y el alta
- [x] 4. `TimeFieldTest`
- [x] 5. Compuertas y prueba en teléfono (Samsung: «1800» → «18:00»; bloqueo 201)
- [x] 6. `Memoria.md`

## T2 — Pruebas
- [x] Unit: `TimeFieldTest`.
- [x] Integración: Data: `BusinessHomeRepositoryImplTest` exige segundos en el bloqueo.
- [x] Seguridad: Security: `SourceSecurityTest` y `ArchitectureTest` verdes.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
