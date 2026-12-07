# NV-101 — «Recibir reservaciones» que sí cambia y cupón que se canjea en el mostrador

> Implementada el 2026-12-04 en `fix/nv-101-reservas-switch-cupon` (Borre). Plantilla: `.specify/templates/tasks-template.md`.

## T1 — Slice liberable
- [ ] 1. Spec aprobada por el revisor
- [x] 2. `reservas-config` con la respuesta corta en 58 (D-101a)
- [x] 3. Aviso del cupón en 55 desde 47 (D-101b)
- [x] 3b. Llegada registrada en 26 y refresco del día de la reserva (D-101c)
- [x] 3c. Enlaces a Explorar que cambian de pestaña (D-101d)
- [x] 3d. La pestaña Perfil abre siempre Perfil (D-101e)
- [x] 4. `docs/routes.md`
- [ ] 5. Compuertas (verdes el 2026-12-07) y prueba en teléfono (falta el aviso del cupón y el switch)
- [x] 6. `Memoria.md`

## T2 — Pruebas
- [x] Data: `reservas-config` con `{reservas_config, version}`.
- [x] Unit: `ReserveViewModel` con y sin `couponTitle`. `ReservationViewModel`: refresco el día de la reserva y al volver.
- [x] Seguridad: `SourceSecurityTest` y `ArchitectureTest`.

## T3 — Aprobación
- [ ] Revisor: Osmar — fecha:
