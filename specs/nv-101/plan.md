# plan.md — NV-101 — «Recibir reservaciones» que sí cambia y cupón que se canjea en el mostrador

> Deriva de `specs/nv-101/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/data`: `BusinessProfileApi.saveConfig` devuelve `SavedConfigDto`; `BusinessProfileRepositoryImpl.setAcceptsReservations` actualiza `acepta_reservas` y `version` (D-101a).
- `navigation`: `ReserveRoute.couponTitle`; 47_DetCupon lo manda.
- `feature/reservations/ui`: `ReserveUiState.couponTitle` y el aviso en 55 (D-101b).
- `res/values/strings.xml`: `reserve_coupon_note`.
- `docs/routes.md`: `ReserveRoute` con `couponTitle`.

## 2. Guardarraíles
- Textos en `strings.xml`; colores y medidas del sistema de diseño.

## 3. Pruebas
- Las de la sección 6 de la spec y la prueba en teléfono contra staging.

## 4. Secuencia
1. Spec.
2. Repositorio y su prueba.
3. Ruta, ViewModel y pantalla de 55.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `detekt` (JDK 17), `lintDebug`, `testDebugUnitTest`, `koverVerify`.
