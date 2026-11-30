# plan.md — NV-63 — Panel con varios negocios

> Deriva de `specs/nv-63/spec.md`. Plantilla: `.specify/templates/plan-template.md`.

## 1. Mapeo
- `feature/business/ui/BusinessPanelScreen.kt`: `BusinessSelector` con `horizontalScroll`; vista previa con dos negocios.
- `feature/business/ui/BusinessPanelViewModel.kt`: `start` limpia el estado al cambiar de negocio y `load` cancela el trabajo anterior.

## 2. Guardarraíles
- El orden de las respuestas lo decide el ViewModel, no la pantalla.

## 3. Pruebas
- `BusinessPanelViewModelTest` y la captura `48_neg_panel_dos_negocios`.

## 4. Secuencia
1. Spec.
2. Selector y ViewModel.
3. Pruebas y captura.
4. Compuertas, teléfono y PR.

## 5. Verificación
- `./gradlew assembleDebug`, `ktlintCheck`, `lintDebug`, `testDebugUnitTest`, `koverVerifyDebug` (detekt: CI).
