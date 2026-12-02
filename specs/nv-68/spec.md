# NV-68 — Pagar el anticipo de una reserva

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 35_Pasarela, 36_PagoError, `DetReserva · *` y las 3 variantes «Pagado» de `NegCheckin · *`. Rama `feat/nv-68-pago-anticipo`. **Sin ejecutar.**

## 1. Objetivo

Que el cliente pague desde la app el anticipo que pide el negocio y que la reserva pase de «apartada» a «confirmada» sin salir de Wherever. Es lo que más bloquea: sin pago no hay variantes «Pagado» ni dinero real.

## 2. Alcance / No-alcance

### Lo que se vio

22_Reserva ya muestra el anticipo, pero la app dice «El pago desde la app llega pronto» (`reservation_held_notice`). La API ya cobra con Stripe y la guía de PaymentSheet está publicada.

### Historias y criterios de aceptación

- [ ] Al confirmar una reserva con anticipo, la app pide `POST /reservas/{id}/pago` con `Idempotency-Key` (UUID por intento) y abre la PaymentSheet de Stripe con el `client_secret`.
- [ ] 35_Pasarela muestra total, negocio, fecha y el aviso de seguridad del frame; la tarjeta solo la captura la PaymentSheet (la app nunca ve número ni CVC).
- [ ] Al cerrar la hoja, la app consulta `GET /pagos/{id}/estado` hasta tener un estado final (con espera corta y tope), y con `reserva_estado: confirmada` abre 23_Confirmacion.
- [ ] Rechazo, cancelación o 3D Secure fallido llevan a 36_PagoError con «Reintentar» (nuevo `Idempotency-Key`) y «Volver»; la reserva sigue apartada hasta su vencimiento.
- [ ] 26_DetReserva muestra «Pagar anticipo» mientras la reserva esté apartada y «Anticipo pagado» después.
- [ ] Se quita el texto «llega pronto» de `reservation_held_notice`.

### No-alcance

- Cambiar `pk_test` por `pk_live`: se hace cuando Stripe pase a modo real, con su propia revisión.
- Guardar tarjetas, Google Pay y reembolsos desde la app (los hace el negocio o la API).

### Estados

Cargando la hoja, procesando, confirmado, rechazado, vencido (la reserva ya no está apartada) y sin red.

### Depende de

Un negocio QA de staging con cobros de Stripe Connect activos (backend nv-95 y nv-98).

## 3. Contratos (API y navegación)

- `POST /api/v1/reservas/{id}/pago` con `Idempotency-Key` y cuerpo `{}` → `{pago_id, client_secret, monto_centavos, moneda, ...}`.
- `GET /api/v1/pagos/{id}/estado` → `{estado, reserva_estado}`.
- Navegación: `bookings/{id}/pay` (35) y `payments/error` (36).

Fuente: `docs/endpoints.md` del backend; se copian a `docs/routes.md` al programar.

## 4. Modelo de datos

`PaymentIntentDto`, `PaymentStatusDto` y `PaymentUiState` en `feature/reservations`. Sin Room: el pago no se guarda en el teléfono.

## 5. Seguridad y privacidad

La tarjeta solo la ve el SDK de Stripe (PCI SAQ A); la app no registra `client_secret` en logs ni lo guarda. La llave publicable sale de `BuildConfig` por variante, nunca hardcodeada en código. `Idempotency-Key` nuevo por intento para no cobrar dos veces.

## 6. Tests / Gates

- Unit: ViewModel del pago (éxito, rechazo, cancelación, vencido, reintento con llave nueva) y mapeo de estados.
- Data: `ReservationsRepositoryImplTest` con MockWebServer: cabecera `Idempotency-Key`, cuerpo vacío y lectura de `pagos/{id}/estado`.
- Security: `SourceSecurityTest` (sin llaves en código) y `ArchitectureTest`; el `client_secret` no aparece en logs.
- Teléfono: tarjeta de prueba 4242 (éxito) y 4000 0000 0000 0002 (rechazo) contra staging con un negocio QA con cobros activos.

## 7. Plan de entrega

Un PR: "feat(nv-68): pagar el anticipo de una reserva". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador (Osmar, 2026-12-02), sin ejecutar.
