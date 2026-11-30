# plan.md — NV-60 — Campo de hora

> Deriva de `specs/nv-60/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/ui/TimeField.kt` (nuevo): `timeFromDigits`, la `VisualTransformation` y `TimeField`.
- `feature/business/ui/BusinessReservationsScreen.kt`: «Desde» y «Hasta» de «Cerrar un horario».
- `feature/business/ui/CouponFormScreen.kt`: horas del cupón.
- `feature/business/ui/BusinessOnboardingScreen.kt`: horario de cada día (`ScheduleTime`).

## 2. Guardarraíles
- Sin lógica de negocio en Composables: el campo solo da forma a lo escrito; la validación sigue en `isValidTime`.
- Componentes del sistema de diseño (`LabeledTextField`).

## 3. Pruebas
- `TimeFieldTest` (Robolectric) y las del alta, reservas y cupón.
- Teléfono contra staging.

## 4. Secuencia
1. Spec.
2. `TimeField` y los tres usos.
3. Pruebas.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
