# plan.md — NV-64 — QR del mostrador

> Deriva de `specs/nv-64/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/data/BusinessProfileApi.kt` y `BusinessProfileRepositoryImpl.kt`: `GET /negocios/{id}/qr`.
- `feature/business/ui/CounterQrViewModel.kt` y `CounterQrScreen.kt` (nuevos); `BusinessHomeScreen.kt` (`BusinessCounterQrDestination`); `ProfileNavigation.kt` y `BusinessProfileScreen.kt` (fila).
- `feature/checkin/domain/Checkin.kt` (`checkinCodeFromQr`) y `feature/checkin/ui/ArrivalViewModel.kt`.
- `strings.xml`: `biz_profile_counter_qr`, `counter_qr_*`.

## 2. Guardarraíles
- Sin lógica en Composables; el QR se dibuja con `QrCode` del sistema de diseño.
- Sin tocar `navigation/` (área de Jorge).

## 3. Pruebas
- `CounterQrViewModelTest`, `ArrivalViewModelTest`, `BusinessProfileRepositoryImplTest` y la captura `neg_qr_mostrador`.

## 4. Secuencia
1. Spec.
2. Datos y dominio.
3. Pantalla y navegación.
4. Pruebas, compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
