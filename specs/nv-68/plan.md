# plan.md — NV-68 — Pagar el anticipo de una reserva

> Deriva de `specs/nv-68/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/reservations`: API, DTO, repositorio, ViewModel y pantalla.
- `res/values/strings.xml`: textos nuevos (sin textos fijos en Kotlin).
- `docs/routes.md`: rutas copiadas del backend.

## 2. Guardarraíles
- Colores y medidas del sistema de diseño; sin hex en Kotlin.
- Sin secretos ni datos personales en logs.

## 3. Pruebas
- Las de la sección 6 de la spec y la prueba en teléfono contra staging.

## 4. Secuencia
1. Confirmar la spec con el revisor.
2. Contrato y repositorio.
3. ViewModel y pantalla.
4. Compuertas, teléfono y PR.

## 4.1 Lo que quedó
- Stripe `com.stripe:paymentsheet` 23.26.0 (excepción E-08) y `BuildConfig.STRIPE_PUBLISHABLE_KEY` validada en `app/build.gradle.kts`.
- `ui/PaymentScreen.kt` + `ui/PaymentViewModel.kt` (35 y 36 en `PaymentRoute`); `ReserveRoute` abre la pasarela si la reserva quedó apartada con anticipo; `ReservationRoute` con «Pagar anticipo» y «Anticipo pagado».

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
