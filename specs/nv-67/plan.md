# plan.md — NV-67 — Check-in con anticipo sin pagar y horas locales en Horas y cupo

> Deriva de `specs/nv-67/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/domain/BusinessHome.kt`: `ReservationStatus.BLOCKED` y `EXPIRED`.
- `feature/business/ui/BusinessCommon.kt`: etiqueta y color de los estados nuevos.
- `feature/business/ui/CheckinViewModel.kt`: `canConfirm` solo con `CONFIRMED`; aviso según el estado; mensaje del 409 según el estado.
- `feature/business/ui/CheckinScreen.kt`: aviso sobre el botón; captura «por pagar».
- `feature/business/data/BusinessCouponsRepositoryImpl.kt`: `slotHour`: instante UTC → `HH:mm` en `BUSINESS_ZONE`; si no se puede leer, lo deja igual.
- `strings.xml`: `business_status_blocked`, `business_status_expired`, `business_checkin_*`.

## 2. Guardarraíles
- La regla de qué se puede confirmar vive en el ViewModel; el Composable solo muestra el aviso.
- Sin `ZoneId.systemDefault()`: la zona es `BUSINESS_ZONE`, como en el resto del modo negocio.

## 3. Pruebas
- `CheckinViewModelTest`, `BusinessCouponsRepositoryImplTest` y capturas de 50 y 55.
- Teléfono contra staging.

## 4. Secuencia
1. Spec.
2. Estados y check-in.
3. Horas locales.
4. Capturas, compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
