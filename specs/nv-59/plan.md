# plan.md — NV-59 — Estados reales del negocio

> Deriva de `specs/nv-59/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/domain/BusinessOnboarding.kt`: `BusinessState` con los cinco estados de la API, `UNKNOWN` y `editable`.
- `feature/business/ui/BusinessHomeViewModel.kt`: el Panel recibe los negocios con `!state.editable`.
- `feature/business/ui/BusinessOnboardingViewModel.kt`: `load` retoma solo `editable` o `IN_REVIEW`.
- `feature/business/domain/BusinessProfile.kt` y `feature/business/ui/BusinessProfileScreen.kt`: sin `publicado`.
- `feature/business/ui/BusinessSamples.kt`: muestra con `aprobado`.

## 2. Guardarraíles
- Sin lógica de negocio en Composables: la regla vive en el dominio (`editable`) y en los ViewModels.
- Lo que la app no conoce no se trata como editable: así no hay 409 en bucle.

## 3. Pruebas
- Unit: `BusinessStateTest`, `BusinessHomeViewModelTest`, `BusinessOnboardingViewModelTest`.
- Data: siguen verdes los repositorios de Negocio.
- Teléfono contra staging con «Cafe Prueba QA» aprobado.

## 4. Secuencia
1. Spec.
2. Dominio y ViewModels.
3. Pruebas.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
