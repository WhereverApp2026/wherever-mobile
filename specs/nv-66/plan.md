# plan.md — NV-66 — Anticipo por persona en Horas y cupo

> Deriva de `specs/nv-66/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/domain/BusinessCoupons.kt`: `CapacityConfig.depositPerPerson` y sus límites.
- `feature/business/data/BusinessCouponsRepositoryImpl.kt`: leer y mandar `anticipo`.
- `feature/business/ui/CapacityViewModel.kt`: encender, apagar y cambiar el monto; `cobros_no_activos`.
- `feature/business/ui/CapacityScreen.kt` y `CapacityActions.kt`: tarjeta como la de 45_NegOper.
- `strings.xml`: `capacity_deposit_*`.

## 2. Guardarraíles
- La forma del `anticipo` vive en el repositorio; el Composable solo envía eventos.

## 3. Pruebas
- `CouponsAndCapacityViewModelsTest`, `BusinessCouponsRepositoryImplTest` y la captura de 55.
- Teléfono contra staging.

## 4. Secuencia
1. Spec.
2. Dominio, datos y ViewModel.
3. Pantalla y captura.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
