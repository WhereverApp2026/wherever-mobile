# plan.md — NV-61 — Primera configuración de reservas

> Deriva de `specs/nv-61/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/domain/BusinessCoupons.kt`: `CapacityConfig.configured`.
- `feature/business/data/BusinessCouponsRepositoryImpl.kt`: `capacity()` sin `reservas_config` y `saveCapacity()` con `acepta_reservas`.
- `feature/business/ui/CapacityViewModel.kt` y `CapacityScreen.kt`: valores propuestos, aviso y mensaje del primer guardado.
- `feature/business/ui/BusinessProfileScreen.kt`: «Configurar» en «Recibir reservaciones».
- `strings.xml`: `capacity_first_setup`, `capacity_first_saved`, `biz_profile_reservations_setup`.

## 2. Guardarraíles
- La regla de `acepta_reservas` vive en el repositorio; el Composable solo navega.

## 3. Pruebas
- `CouponsAndCapacityViewModelsTest` y `BusinessCouponsRepositoryImplTest`.
- Teléfono contra staging.

## 4. Secuencia
1. Spec.
2. Dominio, datos y ViewModel.
3. Pantallas.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
