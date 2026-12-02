# NV-68 — Pagar el anticipo de una reserva

> Rector: `.specify/memory/constitution.md`. Plantilla: `.specify/templates/spec-template.md`. Arquitectura: `specs/nv-04/spec.md`.
> Sale de comparar las rutas del backend con las que llama la app (2026-12-01). **Origen: Figma (Boceto 2).** Frames: 35_Pasarela, 36_PagoError, `DetReserva · *` y las 3 variantes «Pagado» de `NegCheckin · *`. Rama `feat/nv-68-pago-anticipo`. **Implementada (2026-12-01), sin prueba en teléfono.**

## 1. Objetivo

Que el cliente pague desde la app el anticipo que pide el negocio y que la reserva pase de «apartada» a «confirmada» sin salir de Wherever. Es lo que más bloquea: sin pago no hay variantes «Pagado» ni dinero real.

## 2. Alcance / No-alcance

### Lo que se vio

22_Reserva ya muestra el anticipo, pero la app dice «El pago desde la app llega pronto» (`reservation_held_notice`). La API ya cobra con Stripe y la guía de PaymentSheet está publicada.

### Historias y criterios de aceptación

- [x] Al confirmar una reserva con anticipo, la app pide `POST /reservas/{id}/pago` con `Idempotency-Key` (UUID por intento) y abre la PaymentSheet de Stripe con el `client_secret`. (Reservar abre 35_Pasarela; el cobro sale al tocar «Pagar $…», D-68a.)
- [x] 35_Pasarela muestra total, negocio, fecha y el aviso de seguridad del frame; la tarjeta solo la captura la PaymentSheet (la app nunca ve número ni CVC).
- [x] Al cerrar la hoja, la app consulta `GET /pagos/{id}/estado` hasta tener un estado final (cada 2 s, hasta 10 veces), y con `reserva_estado: confirmada` (o `estado: aprobado`) abre 23_Confirmacion. Sin estado final tras el tope: «Tu pago se está procesando» con «Ver mi reservación».
- [x] Rechazo, cancelación o 3D Secure fallido llevan a 36_PagoError con «Reintentar» (nuevo `Idempotency-Key`) y «Volver»; la reserva sigue apartada hasta su vencimiento. Con el apartado vencido (410, o reserva `expirada`/`cancelada`) no hay «Reintentar».
- [x] 26_DetReserva muestra «Pagar anticipo» mientras la reserva esté apartada y «Anticipo pagado» después.
- [x] Se quita el texto «llega pronto» de `reservation_held_notice`.

### No-alcance

- Cambiar `pk_test` por `pk_live`: se hace cuando Stripe pase a modo real, con su propia revisión.
- Guardar tarjetas, Google Pay y reembolsos desde la app (los hace el negocio o la API).

### Estados

Cargando la hoja, procesando, confirmado, rechazado, vencido (la reserva ya no está apartada) y sin red.

### Depende de

Un negocio QA de staging con cobros de Stripe Connect activos (backend nv-95 y nv-98) y la llave `pk_test_` en `local.properties` del equipo que prueba. Ninguno de los dos estaba listo el 2026-12-01: `docs/pruebas-telefono.md` #46.

### Decisiones

- **D-68a** 35_Pasarela no abre la hoja sola: muestra el resumen del frame y el cobro empieza al tocar «Pagar $…». Porqué: el frame tiene su propio botón y así un toque accidental en 22_Reserva no abre Stripe.
- **D-68b** 35 y 36 son estados de una sola ruta (`PaymentRoute(reservationId)`) y un solo ViewModel. Porqué: «Reintentar» necesita el mismo ViewModel para pedir otro pago con llave nueva; con dos rutas habría que pasar resultados entre pantallas.
- **D-68c** Cerrar la hoja sin pagar cuenta como cancelación y lleva a 36_PagoError, como pide el criterio; el texto dice que no hubo cargo.
- **D-68d** Un 409 al pedir el cobro se resuelve leyendo la reserva: si ya está pagada (`ya_pagada`) abre 23_Confirmacion; si no (`estado_no_permite`), 36 sin «Reintentar». Porqué: `AppError` no lleva el `codigo` específico y no hace falta cambiarlo.
- **D-68e** Stripe entra como excepción de stack E-08 (`com.stripe:paymentsheet` 23.26.0, MIT), pendiente de firma de Osmar en la constitución.
- **D-68f** «Anticipo pagado» se deduce de la reserva (anticipo > 0 y estado `pendiente`, `confirmada`, `asistio` o `no_asistio`): `ReservaResponse` no trae el pago. La reserva con anticipo nace `bloqueada` y solo sale de ahí pagada, vencida o cancelada.

## 3. Contratos (API y navegación)

- `POST /api/v1/reservas/{id}/pago` con `Idempotency-Key` y cuerpo `{}` → `{pago_id, client_secret, monto_centavos, moneda, ...}`.
- `GET /api/v1/pagos/{id}/estado` → `{estado, reserva_estado}`.
- Navegación: `PaymentRoute(reservationId)` para 35 y 36 (D-68b); al confirmar abre `ReservationRoute(id)` (23_Confirmacion) y reemplaza al detalle anterior si se llegó desde él.
- Llave publicable: `BuildConfig.STRIPE_PUBLISHABLE_KEY`, de `STRIPE_PUBLISHABLE_KEY` en `local.properties` o `WHEREVER_STRIPE_PUBLISHABLE_KEY` en el entorno. El build falla con cualquier valor que no sea `pk_test_…`; vacía, la pasarela avisa que el pago no está disponible.

Fuente: `docs/endpoints.md` del backend (filas de `POST /reservas/{id}/pago` y `GET /pagos/{id}/estado`), copiadas en `docs/routes.md` § Contratos del pago del anticipo.

## 4. Modelo de datos

`StartPaymentDto` (`{}`), `PaymentIntentDto` y `PaymentStatusDto` en `data/ReservationsApi.kt`; `DepositPayment`, `PaymentState`, `PaymentStatus` y `PaymentsConfig` en `domain/Payments.kt`; `PaymentUiState`, `PaymentStage` y `PaymentFailure` en `ui/PaymentViewModel.kt`. Sin Room: el pago no se guarda en el teléfono.

## 5. Seguridad y privacidad

La tarjeta solo la ve el SDK de Stripe (PCI SAQ A); la app no registra `client_secret` en logs ni lo guarda: vive en el evento que abre la hoja, `toString()` de `DepositPayment`, `PaymentIntentDto` y `PaymentSheetRequest` no lo muestra, y la ruta solo lleva el id de la reserva. La llave publicable sale de `BuildConfig` por variante, nunca hardcodeada en código. `Idempotency-Key` nuevo por intento para no cobrar dos veces.

## 6. Tests / Gates

- [x] Unit: `feature/reservations/ui/PaymentViewModelTest.kt` (éxito, rechazo en la hoja y en el estado, cancelación, vencido, pago tardío cancelado, 409 ya pagada, tope, red, sin llave y reintento con llave nueva) y `ReservationsViewModelsTest` (Reservar abre la pasarela si quedó apartada con anticipo).
- [x] Data: `integration/ReservationsIntegrationTest.kt` (la suite Data de reservas; no existe un `ReservationsRepositoryImplTest` aparte) con MockWebServer y la cadena de red real: cabecera `Idempotency-Key`, cuerpo `{}`, lectura de `pagos/{id}/estado`, 410/409/503 y el `client_secret` fuera de los logs.
- [x] Security: `SourceSecurityTest` (sin llaves de Stripe en código ni en Gradle, solo `pk_test_`, ruta sin secreto, `client_secret` solo en datos y pasarela) y `ArchitectureTest`.
- [ ] Teléfono: tarjeta de prueba 4242 (éxito) y 4000 0000 0000 0002 (rechazo) contra staging con un negocio QA con cobros activos (`docs/pruebas-telefono.md` #46).

## 7. Plan de entrega

Un PR: "feat(nv-68): pagar el anticipo de una reserva". Ver `plan.md`, `task.md` y `checklists/gates.md`.

## Aprobación
- [ ] Revisor: Osmar — fecha:
- [ ] CHECKLIST_PR.md OK
- [ ] Sin conflicto con constitución

**Estado:** Borrador con evidencia (2026-12-01): implementada en `feat/nv-68-pago-anticipo`, compuertas locales verdes, sin prueba en teléfono. Falta la firma de Osmar (spec y E-08).
