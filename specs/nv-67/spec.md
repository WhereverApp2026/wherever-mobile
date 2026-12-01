# NV-67 — Check-in con anticipo sin pagar y horas locales en Horas y cupo

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba de nv-66 en el Samsung SM-A315G contra staging (2026-12-01, `docs/pruebas-telefono.md` #44). Rama `fix/nv-67-checkin-anticipo-horas`, desde `main`. Toca `nv-35` (50_NegCheckin) y `nv-37` (55_NegHoras).

## 1. Objetivo

Que el dueño entienda por qué no puede confirmar la llegada de una reserva con anticipo sin pagar, y que vea los turnos de Horas y cupo a su hora local.

## 2. Alcance / No-alcance

### Lo que se vio

- **Check-in:** la reserva AXEL59 de Borre (2 personas, anticipo de $60 sin pagar) sale en 50_NegCheckin con «Pago pendiente» y «Confirmar llegada» activo. Al tocarlo, `POST /negocios/{id}/reservas/escanear` responde 409 y la app dice «Este código ya se usó», pero el código no se había usado.
  - El backend (`internal/reservas/service.go`, `Escanear`) responde 409 `codigo_ya_usado` a toda reserva que no esté `confirmada`: también a `bloqueada` (apartada mientras se paga el anticipo), `pendiente` (confirmación manual) y `expirada`.
  - `canConfirm` (`CheckinViewModel`) solo mira que haya código, y `ReservationStatus` no conoce `bloqueada` ni `expirada` (caen en `OTHER`).
- **Horas y cupo:** `GET /lugares/{id}/disponibilidad` manda `hora` como instante UTC (`time.Time`, p. ej. `2026-12-02T00:00:00Z`). 55_NegHoras la muestra tal cual en lugar de «18:00».

### Historias y criterios de aceptación

- [ ] `ReservationStatus` conoce `bloqueada` y `expirada`; la agenda (49_NegReservas) y la pastilla de estado las muestran con su nombre («Por pagar», «Expirada»).
- [ ] En 50_NegCheckin, «Confirmar llegada» solo se activa con una reserva `confirmada` (D-67a).
- [ ] Con una reserva `bloqueada`, se ve el aviso «El anticipo aún no está pagado. La reserva se confirma cuando tu cliente pague.» y el botón queda desactivado.
- [ ] Con una reserva `pendiente`, el aviso dice que primero hay que confirmarla en Reservas; con `expirada` o `cancelada`, que ya no está vigente.
- [ ] Si la API responde 409 de todos modos, el mensaje sale del estado de la reserva; «Este código ya se usó» solo con `asistio` (o sin reserva cargada).
- [ ] 55_NegHoras muestra cada turno como `HH:mm` en la zona del teléfono (D-67b); si `hora` no es un instante válido, se muestra como llega.

### Decisiones

- **D-67a — se confirma solo lo `confirmada`.** Es la regla del backend (`Escanear`). La app la aplica antes de llamar para no mostrar un 409 engañoso. Figma no dibuja el botón desactivado: se anota para Jorge en `docs/revision-jorge.md`.
- **D-67b — hora local del teléfono.** El dueño está en el negocio, así que la zona del teléfono es la del negocio. La zona sale del `Clock` que `CapacityViewModel` ya recibe inyectado (`AGENTS.md` §7).

### No-alcance

- Pagar el anticipo desde la app (35_Pasarela, nv-27) y las variantes `NegCheckin · *` «Pagado».
- Diferencias de texto con Figma en 50 («Pendiente» frente a «Pago pendiente», «Reprogramar» frente a «Contactar», fila «Cupón»).
- Código propio del 409 en el backend (`anticipo_pendiente`): pedido a Osmar en `docs/pendientes.md`.

### Estados

Nuevos en 50: aviso de anticipo sin pagar, de reserva por confirmar y de reserva no vigente, con el botón desactivado.

## 3. Contratos (API y navegación)

Sin rutas ni llamadas nuevas. Se leen mejor dos respuestas: `estado` de la reserva (`bloqueada`, `pendiente`, `confirmada`, `asistio`, `no_asistio`, `expirada`, `cancelada`) y `horarios[].hora` de `disponibilidad` (instante RFC 3339 en UTC).

## 4. Modelo de datos

`ReservationStatus.BLOCKED` y `EXPIRED`. `HourSlot.hour` sigue como texto ya convertido a `HH:mm` local. Sin Room.

## 5. Seguridad y privacidad

Sin datos nuevos. Nada nuevo en los logs.

## 6. Tests / Gates

- Unit: `CheckinViewModelTest` (o el test que hoy cubre el check-in): `bloqueada` no confirma y expone el aviso; 409 con `asistio` dice «ya se usó»; con `bloqueada`, el aviso del anticipo.
- Unit: `localHour`: `2026-12-02T00:00:00Z` → `18:00` con `America/Mexico_City`; una hora que no es instante se deja igual. `CouponsAndCapacityViewModelsTest`: los turnos salen en hora local con el reloj de prueba.
- Data: `BusinessHomeRepositoryImplTest`: `bloqueada` y `expirada` se leen.
- Capturas: `50_neg_checkin_por_pagar`; las de 55 con horas locales.
- Security y Arquitectura: `SourceSecurityTest` y `ArchitectureTest` verdes.
- Prueba en teléfono: anticipo de $30 en Café Prueba QA; Borre reserva; el check-in muestra el aviso con el botón desactivado; 55 muestra los turnos en hora local.

## 7. Plan de entrega

Un PR contra `main`: "fix(nv-67): check-in con anticipo sin pagar y horas locales en Horas y cupo". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Borre, 2026-12-01).
