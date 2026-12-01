# NV-62 — La agenda del negocio no leía las reservas (anticipo)

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de la prueba en el Samsung SM-A315G contra staging del 2026-11-30 (Borre reserva en «Cafe Prueba QA»; Prueba QA la busca). Rama `fix/nv-62-anticipo-agenda`. Toca `nv-35` (49_NegReservas, 50_NegCheckin).

## 1. Objetivo

Que la agenda del negocio muestre las reservas reales.

## 2. Alcance / No-alcance

### Lo que se vio

Borre reservó para el martes 1 a las 13:00 (la disponibilidad pública bajó de 10 a 8 lugares), pero en 49_NegReservas → Próximas la reserva no aparecía.

### Causa

En `GET /negocios/{id}/reservas` (y en las respuestas de check-in y de cambio de estado), el backend manda `anticipo` como objeto `{monto_centavos, tipo}` (`AgendaItem`/`Anticipo` de `internal/reservas`). `ReservationDto` lo esperaba como número, así que con la primera reserva real la respuesta no se podía leer. Con la lista vacía no fallaba, y las pruebas usaban `"anticipo":7400`, el formato que esperaba la app y no el de la API.

### Historias y criterios de aceptación

- [x] `ReservationDto.deposit` es `AgendaDepositDto(monto_centavos, tipo)`; el dominio sigue con los centavos (`Reservation.deposit`).
- [x] Las pruebas de datos y de seguridad usan el JSON real del backend.
- [x] `ChargeDto` (`GET …/cobro`) no cambia: ahí `anticipo` sí es un número (`CobroResponse` de `internal/pagos`).

### No-alcance

- Mostrar el tipo de anticipo (fijo, porcentaje, por persona): la maqueta solo muestra el monto.

### Estados

Sin estados nuevos.

## 3. Contratos (API y navegación)

Sin cambios del lado de la API; la app ahora lee el contrato como es.

## 4. Modelo de datos

`AgendaDepositDto` (datos). Sin cambios en el dominio ni en Room.

## 5. Seguridad y privacidad

Sin cambios.

## 6. Tests / Gates

- Unit: siguen verdes las de 49 y 50 (`BusinessReservationsViewModelTest`, check-in).
- Data: `BusinessHomeRepositoryImplTest` con `anticipo` como objeto lee 7400 centavos.
- Security: `BusinessClientsSecurityTest` con el JSON real; `SourceSecurityTest` y `ArchitectureTest` verdes.
- Prueba en teléfono: la reserva de Borre aparece en 49_NegReservas → Próximas.

## 7. Plan de entrega

Un PR: "fix(nv-62): la agenda del negocio lee el anticipo como objeto". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (Borre, 2026-11-30): con el arreglo, la reserva de Borre (martes 1, 13:00, 2 personas) aparece en 49_NegReservas → Próximas. Pendiente de Osmar.
